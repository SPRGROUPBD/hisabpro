package com.example.data.repository

import android.content.Context
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.core.util.AppCurrency
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.core.util.NotificationHelper
import com.example.core.util.SecurityUtils
import com.example.data.local.AppSettings
import com.example.data.local.BudgetAlertEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultSeeds
import com.example.data.local.HisabProDao
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SavingsAllocationEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SettingsStore
import com.example.data.local.SyncQueueEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WalletEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.BudgetStatus
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class HisabProRepository(
    private val context: Context,
    private val dao: HisabProDao,
    val settingsStore: SettingsStore
) {
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    fun observeUser(uid: String): Flow<UserProfileEntity?> = dao.observeUser(uid)
    fun observeWallets(uid: String): Flow<List<WalletEntity>> = dao.observeWallets(uid)
    fun observeCategories(uid: String): Flow<List<CategoryEntity>> = dao.observeCategories(uid)
    fun observeTransactions(uid: String): Flow<List<TransactionEntity>> = dao.observeTransactions(uid)
    fun observeBudgets(uid: String): Flow<List<BudgetEntity>> = dao.observeBudgets(uid)
    fun observeBudgetAlerts(uid: String): Flow<List<BudgetAlertEntity>> = dao.observeBudgetAlerts(uid)
    fun observeSavingsGoals(uid: String): Flow<List<SavingsGoalEntity>> = dao.observeSavingsGoals(uid)
    fun observeSavingsAllocations(uid: String): Flow<List<SavingsAllocationEntity>> = dao.observeSavingsAllocations(uid)
    fun observeLoans(uid: String): Flow<List<LoanEntity>> = dao.observeLoans(uid)
    fun observeLoanPayments(uid: String): Flow<List<LoanPaymentEntity>> = dao.observeLoanPayments(uid)
    fun observeRecurringRules(uid: String): Flow<List<RecurringRuleEntity>> = dao.observeRecurringRules(uid)
    fun observePendingSyncCount(uid: String): Flow<Int> = dao.observePendingSyncCount(uid)

    // --- Authentication (Offline Local Multi-User) ---
    suspend fun registerUser(name: String, email: String, password: String): Result<UserProfileEntity> {
        val cleanEmail = email.trim().lowercase()
        val existing = dao.getUserByEmail(cleanEmail)
        if (existing != null) return Result.failure(IllegalStateException("EMAIL_EXISTS"))
        val uid = "uid_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashSecret(password, salt)
        val now = System.currentTimeMillis()
        val user = UserProfileEntity(uid, name.trim(), cleanEmail, hash, salt, now, now)
        dao.insertUser(user)
        // Seed structural categories and default wallets (NO fake transactions)
        dao.insertCategories(DefaultSeeds.defaultCategories(uid))
        dao.upsertWallets(DefaultSeeds.defaultWallets(uid))
        settingsStore.setActiveUserId(uid)
        return Result.success(user)
    }

    suspend fun loginUser(email: String, password: String): Result<UserProfileEntity> {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalStateException("AUTH_FAILED"))
        if (!SecurityUtils.verifySecret(password, user.passwordSalt, user.passwordHash)) {
            return Result.failure(IllegalStateException("AUTH_FAILED"))
        }
        ensureDefaultsSeeded(user.uid)
        settingsStore.setActiveUserId(user.uid)
        return Result.success(user)
    }

    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail)
            ?: return Result.failure(IllegalStateException("ACCOUNT_NOT_FOUND"))
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashSecret(newPassword, salt)
        dao.updateUser(user.copy(passwordHash = hash, passwordSalt = salt, updatedAt = System.currentTimeMillis()))
        return Result.success(Unit)
    }

    suspend fun logout() {
        settingsStore.setActiveUserId(null)
    }

    suspend fun deleteAccount(uid: String) {
        dao.purgeUserAccount(uid)
        settingsStore.clearPin()
        settingsStore.setActiveUserId(null)
    }

    suspend fun ensureDefaultsSeeded(uid: String) {
        if (dao.getCategories(uid).isEmpty()) {
            dao.insertCategories(DefaultSeeds.defaultCategories(uid))
        }
        if (dao.getWallets(uid).isEmpty()) {
            dao.upsertWallets(DefaultSeeds.defaultWallets(uid))
        }
    }

    // --- Transactions ---
    suspend fun saveTransaction(
        userId: String,
        existingId: String? = null,
        type: TransactionType,
        amountPoisha: Long,
        categoryId: String,
        walletId: String,
        timestamp: Long,
        paymentMethod: String,
        description: String,
        note: String,
        linkedTransactionId: String? = null,
        occurrenceId: String? = null
    ): Result<TransactionEntity> {
        if (amountPoisha <= 0L) return Result.failure(IllegalArgumentException("INVALID_AMOUNT"))
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getTransactionById(userId, it) }
        val tx = TransactionEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            type = type.key,
            amountPoisha = amountPoisha,
            categoryId = categoryId,
            walletId = walletId,
            timestamp = timestamp,
            paymentMethod = paymentMethod,
            description = description.trim(),
            note = note.trim(),
            linkedTransactionId = linkedTransactionId ?: existing?.linkedTransactionId,
            occurrenceId = occurrenceId ?: existing?.occurrenceId,
            version = (existing?.version ?: 0L) + 1L,
            syncStatus = "PENDING",
            isDeleted = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertTransaction(tx)
        enqueueSync(userId, "transaction", tx.id, "UPSERT", transactionToJson(tx), tx.version, tx.updatedAt)
        if (type == TransactionType.EXPENSE) {
            checkBudgetThresholds(userId, timestamp)
        }
        return Result.success(tx)
    }

    suspend fun deleteTransaction(userId: String, txId: String) {
        val tx = dao.getTransactionById(userId, txId) ?: return
        val now = System.currentTimeMillis()
        val deleted = tx.copy(isDeleted = true, version = tx.version + 1L, syncStatus = "PENDING", updatedAt = now)
        dao.upsertTransaction(deleted)
        enqueueSync(userId, "transaction", deleted.id, "DELETE", transactionToJson(deleted), deleted.version, now)
        // If linked transfer leg, soft-delete paired record atomically
        tx.linkedTransactionId?.let { pairedId ->
            val paired = dao.getTransactionById(userId, pairedId)
            if (paired != null && !paired.isDeleted && paired.type.startsWith("TRANSFER")) {
                val pDel = paired.copy(isDeleted = true, version = paired.version + 1L, syncStatus = "PENDING", updatedAt = now)
                dao.upsertTransaction(pDel)
                enqueueSync(userId, "transaction", pDel.id, "DELETE", transactionToJson(pDel), pDel.version, now)
            }
        }
    }

    suspend fun createTransfer(
        userId: String,
        fromWalletId: String,
        toWalletId: String,
        amountPoisha: Long,
        timestamp: Long,
        description: String,
        note: String
    ): Result<Unit> {
        if (amountPoisha <= 0L) return Result.failure(IllegalArgumentException("INVALID_AMOUNT"))
        if (fromWalletId == toWalletId) return Result.failure(IllegalArgumentException("SAME_WALLET"))
        val now = System.currentTimeMillis()
        val outId = UUID.randomUUID().toString()
        val inId = UUID.randomUUID().toString()
        val desc = description.trim().ifBlank { "Wallet Transfer" }
        val outTx = TransactionEntity(
            id = outId,
            userId = userId,
            type = TransactionType.TRANSFER_OUT.key,
            amountPoisha = amountPoisha,
            categoryId = "sys_transfer",
            walletId = fromWalletId,
            timestamp = timestamp,
            paymentMethod = "BANK_TRANSFER",
            description = desc,
            note = note.trim(),
            linkedTransactionId = inId,
            version = 1L,
            syncStatus = "PENDING",
            isDeleted = false,
            createdAt = now,
            updatedAt = now
        )
        val inTx = TransactionEntity(
            id = inId,
            userId = userId,
            type = TransactionType.TRANSFER_IN.key,
            amountPoisha = amountPoisha,
            categoryId = "sys_transfer",
            walletId = toWalletId,
            timestamp = timestamp,
            paymentMethod = "BANK_TRANSFER",
            description = desc,
            note = note.trim(),
            linkedTransactionId = outId,
            version = 1L,
            syncStatus = "PENDING",
            isDeleted = false,
            createdAt = now,
            updatedAt = now
        )
        val outSync = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            entityType = "transaction",
            entityId = outId,
            operation = "UPSERT",
            payloadJson = transactionToJson(outTx),
            version = 1L,
            updatedAt = now
        )
        val inSync = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            entityType = "transaction",
            entityId = inId,
            operation = "UPSERT",
            payloadJson = transactionToJson(inTx),
            version = 1L,
            updatedAt = now
        )
        dao.insertTransferAtomically(outTx, inTx, outSync, inSync)
        return Result.success(Unit)
    }

    // --- Wallets ---
    suspend fun saveWallet(
        userId: String,
        existingId: String? = null,
        name: String,
        type: String,
        openingBalancePoisha: Long,
        colorHex: Long
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { id -> dao.getWallets(userId).firstOrNull { it.id == id } }
        val wallet = WalletEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim(),
            type = type,
            openingBalancePoisha = openingBalancePoisha,
            colorHex = colorHex,
            isDefault = existing?.isDefault ?: false,
            version = (existing?.version ?: 0L) + 1L,
            isDeleted = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertWallet(wallet)
        enqueueSync(userId, "wallet", wallet.id, "UPSERT", walletToJson(wallet), wallet.version, now)
    }

    suspend fun deleteWallet(userId: String, walletId: String): Result<Unit> {
        val active = dao.getWallets(userId)
        if (active.size <= 1) return Result.failure(IllegalStateException("LAST_WALLET"))
        val target = active.firstOrNull { it.id == walletId } ?: return Result.success(Unit)
        val now = System.currentTimeMillis()
        val deleted = target.copy(isDeleted = true, version = target.version + 1L, updatedAt = now)
        dao.upsertWallet(deleted)
        enqueueSync(userId, "wallet", deleted.id, "DELETE", walletToJson(deleted), deleted.version, now)
        return Result.success(Unit)
    }

    // --- Budgets & Deduplicated 70/90/100% Warnings ---
    suspend fun saveBudget(
        userId: String,
        existingId: String? = null,
        categoryId: String?,
        limitPoisha: Long,
        year: Int,
        month: Int
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { id -> dao.getBudgets(userId).firstOrNull { it.id == id } }
            ?: dao.getBudgets(userId).firstOrNull {
                it.categoryId == categoryId && it.year == year && it.month == month
            }
        val budget = BudgetEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            categoryId = categoryId,
            limitPoisha = limitPoisha,
            year = year,
            month = month,
            version = (existing?.version ?: 0L) + 1L,
            isDeleted = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertBudget(budget)
        enqueueSync(userId, "budget", budget.id, "UPSERT", budgetToJson(budget), budget.version, now)
        checkBudgetThresholds(userId, DateUtils.timestampForDay(year, month, 1))
    }

    suspend fun deleteBudget(userId: String, budgetId: String) {
        val existing = dao.getBudgets(userId).firstOrNull { it.id == budgetId } ?: return
        val now = System.currentTimeMillis()
        val deleted = existing.copy(isDeleted = true, version = existing.version + 1L, updatedAt = now)
        dao.upsertBudget(deleted)
        enqueueSync(userId, "budget", deleted.id, "DELETE", budgetToJson(deleted), deleted.version, now)
    }

    suspend fun checkBudgetThresholds(userId: String, timestamp: Long) {
        val settings = settingsStore.settingsFlow.first()
        val strings = stringsFor(settings.language)
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val periodKey = DateUtils.yearMonthKey(year, month)
        val budgets = dao.getBudgets(userId).filter { it.year == year && it.month == month }
        if (budgets.isEmpty()) return
        val txs = dao.getTransactions(userId)

        for (budget in budgets) {
            val used = AccountingCalculator.expenseForCategoryInMonth(txs, budget.categoryId, year, month)
            val status = BudgetStatus(budget.id, budget.categoryId, budget.limitPoisha, used, year, month)
            val threshold = status.triggeredThreshold ?: continue
            // Prevent duplicate alert for the same threshold & period
            val alreadyAlerted = dao.countBudgetAlert(userId, budget.id, periodKey, threshold) > 0
            if (alreadyAlerted) continue
            val alertId = "${budget.id}_${periodKey}_${threshold}"
            val inserted = dao.insertBudgetAlert(
                BudgetAlertEntity(alertId, userId, budget.id, periodKey, threshold)
            )
            if (inserted > 0L && settings.notifBudget) {
                val label = budget.categoryId?.let { strings.categoryName(it) } ?: strings.overallMonthlyBudget
                val msg = when (threshold) {
                    100 -> strings.budgetWarning100
                    90 -> strings.budgetWarning90
                    else -> strings.budgetWarning70
                }
                val usedStr = MoneyUtils.formatPoisha(used, settings.currency, settings.language)
                val limitStr = MoneyUtils.formatPoisha(budget.limitPoisha, settings.currency, settings.language)
                NotificationHelper.showNotification(
                    context = context,
                    channelId = NotificationHelper.CHANNEL_BUDGET,
                    notificationId = alertId.hashCode(),
                    title = "$label — $msg",
                    body = "$usedStr / $limitStr"
                )
            }
        }
    }

    // --- Savings Goals (tracked separately from expenses) ---
    suspend fun saveSavingsGoal(
        userId: String,
        existingId: String? = null,
        name: String,
        targetAmountPoisha: Long,
        targetDateMillis: Long,
        description: String
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { dao.getSavingsGoalById(userId, it) }
        val goal = SavingsGoalEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim(),
            targetAmountPoisha = targetAmountPoisha,
            currentAmountPoisha = existing?.currentAmountPoisha ?: 0L,
            targetDateMillis = targetDateMillis,
            description = description.trim(),
            completedNotified = existing?.completedNotified ?: false,
            version = (existing?.version ?: 0L) + 1L,
            isDeleted = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertSavingsGoal(goal)
        enqueueSync(userId, "savingsGoal", goal.id, "UPSERT", savingsToJson(goal), goal.version, now)
    }

    suspend fun allocateToSavingsGoal(
        userId: String,
        goalId: String,
        deltaPoisha: Long,
        note: String
    ): Result<Unit> {
        val goal = dao.getSavingsGoalById(userId, goalId) ?: return Result.failure(IllegalArgumentException("NOT_FOUND"))
        val newAmount = goal.currentAmountPoisha + deltaPoisha
        if (newAmount < 0L) return Result.failure(IllegalArgumentException("EXCEEDS_BALANCE"))
        val now = System.currentTimeMillis()
        val justCompleted = newAmount >= goal.targetAmountPoisha && !goal.completedNotified
        val updated = goal.copy(
            currentAmountPoisha = newAmount,
            completedNotified = goal.completedNotified || justCompleted,
            version = goal.version + 1L,
            updatedAt = now
        )
        dao.upsertSavingsGoal(updated)
        dao.insertSavingsAllocation(
            SavingsAllocationEntity(UUID.randomUUID().toString(), userId, goalId, deltaPoisha, note.trim(), now)
        )
        enqueueSync(userId, "savingsGoal", updated.id, "UPSERT", savingsToJson(updated), updated.version, now)
        if (justCompleted) {
            val settings = settingsStore.settingsFlow.first()
            if (settings.notifSavingsGoal) {
                val strings = stringsFor(settings.language)
                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.CHANNEL_SAVINGS,
                    goalId.hashCode(),
                    goal.name,
                    strings.goalCompleted
                )
            }
        }
        return Result.success(Unit)
    }

    suspend fun deleteSavingsGoal(userId: String, goalId: String) {
        val goal = dao.getSavingsGoalById(userId, goalId) ?: return
        val now = System.currentTimeMillis()
        val deleted = goal.copy(isDeleted = true, version = goal.version + 1L, updatedAt = now)
        dao.upsertSavingsGoal(deleted)
        enqueueSync(userId, "savingsGoal", deleted.id, "DELETE", savingsToJson(deleted), deleted.version, now)
    }

    // --- Loans & Dues (excluded from income/expense) ---
    suspend fun saveLoan(
        userId: String,
        type: String,
        personName: String,
        principalPoisha: Long,
        dateMillis: Long,
        dueDateMillis: Long,
        description: String
    ) {
        val now = System.currentTimeMillis()
        val loan = LoanEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            type = type,
            personName = personName.trim(),
            principalPoisha = principalPoisha,
            repaidPoisha = 0L,
            dateMillis = dateMillis,
            dueDateMillis = dueDateMillis,
            description = description.trim(),
            version = 1L,
            isDeleted = false,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertLoan(loan)
        enqueueSync(userId, "loan", loan.id, "UPSERT", loanToJson(loan), loan.version, now)
    }

    suspend fun recordLoanRepayment(
        userId: String,
        loanId: String,
        amountPoisha: Long,
        note: String
    ): Result<Unit> {
        val loan = dao.getLoanById(userId, loanId) ?: return Result.failure(IllegalArgumentException("NOT_FOUND"))
        val remaining = loan.principalPoisha - loan.repaidPoisha
        if (amountPoisha <= 0L || amountPoisha > remaining) {
            return Result.failure(IllegalArgumentException("EXCEEDS_REMAINING"))
        }
        val now = System.currentTimeMillis()
        val updated = loan.copy(
            repaidPoisha = loan.repaidPoisha + amountPoisha,
            version = loan.version + 1L,
            updatedAt = now
        )
        dao.upsertLoan(updated)
        dao.insertLoanPayment(
            LoanPaymentEntity(UUID.randomUUID().toString(), userId, loanId, amountPoisha, note.trim(), now)
        )
        enqueueSync(userId, "loan", updated.id, "UPSERT", loanToJson(updated), updated.version, now)
        return Result.success(Unit)
    }

    suspend fun deleteLoan(userId: String, loanId: String) {
        val loan = dao.getLoanById(userId, loanId) ?: return
        val now = System.currentTimeMillis()
        val deleted = loan.copy(isDeleted = true, version = loan.version + 1L, updatedAt = now)
        dao.upsertLoan(deleted)
        enqueueSync(userId, "loan", deleted.id, "DELETE", loanToJson(deleted), deleted.version, now)
    }

    // --- Recurring Transactions (Idempotent Occurrence IDs) ---
    suspend fun saveRecurringRule(
        userId: String,
        existingId: String? = null,
        type: String,
        amountPoisha: Long,
        categoryId: String,
        walletId: String,
        paymentMethod: String,
        description: String,
        frequency: String,
        startDateMillis: Long,
        endDateMillis: Long?,
        isActive: Boolean
    ) {
        val now = System.currentTimeMillis()
        val existing = existingId?.let { id -> dao.getRecurringRules(userId).firstOrNull { it.id == id } }
        val rule = RecurringRuleEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            type = type,
            amountPoisha = amountPoisha,
            categoryId = categoryId,
            walletId = walletId,
            paymentMethod = paymentMethod,
            description = description.trim(),
            frequency = frequency,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            nextDueDateMillis = existing?.nextDueDateMillis ?: startDateMillis,
            isActive = isActive,
            version = (existing?.version ?: 0L) + 1L,
            isDeleted = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertRecurringRule(rule)
        enqueueSync(userId, "recurring", rule.id, "UPSERT", recurringToJson(rule), rule.version, now)
    }

    suspend fun toggleRecurringActive(userId: String, ruleId: String) {
        val rule = dao.getRecurringRules(userId).firstOrNull { it.id == ruleId } ?: return
        val now = System.currentTimeMillis()
        val updated = rule.copy(isActive = !rule.isActive, version = rule.version + 1L, updatedAt = now)
        dao.upsertRecurringRule(updated)
        enqueueSync(userId, "recurring", updated.id, "UPSERT", recurringToJson(updated), updated.version, now)
    }

    suspend fun deleteRecurringRule(userId: String, ruleId: String) {
        val rule = dao.getRecurringRules(userId).firstOrNull { it.id == ruleId } ?: return
        val now = System.currentTimeMillis()
        val deleted = rule.copy(isDeleted = true, version = rule.version + 1L, updatedAt = now)
        dao.upsertRecurringRule(deleted)
        enqueueSync(userId, "recurring", deleted.id, "DELETE", recurringToJson(deleted), deleted.version, now)
    }

    suspend fun processDueRecurringRules(userId: String, nowMillis: Long = System.currentTimeMillis()): Int {
        val rules = dao.getRecurringRules(userId).filter { it.isActive }
        var createdCount = 0
        for (rule in rules) {
            var due = rule.nextDueDateMillis
            var safety = 0
            while (due <= nowMillis && safety < 36) {
                if (rule.endDateMillis != null && due > rule.endDateMillis) break
                val occurrenceId = "rec_${rule.id}_${DateUtils.dayKey(due)}"
                if (dao.getTransactionByOccurrenceId(occurrenceId) == null) {
                    val txType = if (rule.type == TransactionType.INCOME.key) TransactionType.INCOME else TransactionType.EXPENSE
                    saveTransaction(
                        userId = userId,
                        type = txType,
                        amountPoisha = rule.amountPoisha,
                        categoryId = rule.categoryId,
                        walletId = rule.walletId,
                        timestamp = due,
                        paymentMethod = rule.paymentMethod,
                        description = rule.description,
                        note = "",
                        occurrenceId = occurrenceId
                    )
                    createdCount++
                }
                due = DateUtils.nextOccurrenceMillis(due, rule.frequency)
                safety++
            }
            if (due != rule.nextDueDateMillis) {
                val updated = rule.copy(
                    nextDueDateMillis = due,
                    isActive = rule.endDateMillis == null || due <= rule.endDateMillis,
                    version = rule.version + 1L,
                    updatedAt = nowMillis
                )
                dao.upsertRecurringRule(updated)
            }
        }
        if (createdCount > 0) {
            val settings = settingsStore.settingsFlow.first()
            if (settings.notifRecurring) {
                val strings = stringsFor(settings.language)
                NotificationHelper.showNotification(
                    context,
                    NotificationHelper.CHANNEL_RECURRING,
                    9012,
                    strings.recurringTransactions,
                    "$createdCount ${strings.recurringProcessedMsg}"
                )
            }
        }
        return createdCount
    }

    // --- Backup & Restore (Full JSON) ---
    suspend fun exportBackupJson(userId: String): String {
        val root = JSONObject()
        root.put("app", "HisabPro")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("userId", userId)

        val wallets = JSONArray().apply {
            dao.getWallets(userId).forEach { put(JSONObject(walletToJson(it))) }
        }
        val transactions = JSONArray().apply {
            dao.getTransactions(userId).forEach { put(JSONObject(transactionToJson(it))) }
        }
        val budgets = JSONArray().apply {
            dao.getBudgets(userId).forEach { put(JSONObject(budgetToJson(it))) }
        }
        val savings = JSONArray().apply {
            dao.getSavingsGoals(userId).forEach { put(JSONObject(savingsToJson(it))) }
        }
        val loans = JSONArray().apply {
            dao.getLoans(userId).forEach { put(JSONObject(loanToJson(it))) }
        }
        val recurring = JSONArray().apply {
            dao.getRecurringRules(userId).forEach { put(JSONObject(recurringToJson(it))) }
        }
        root.put("wallets", wallets)
        root.put("transactions", transactions)
        root.put("budgets", budgets)
        root.put("savingsGoals", savings)
        root.put("loans", loans)
        root.put("recurringRules", recurring)
        return root.toString(2)
    }

    suspend fun restoreBackupJson(userId: String, json: String): Result<Int> {
        return try {
            val root = JSONObject(json)
            var count = 0
            root.optJSONArray("wallets")?.let { arr ->
                val list = mutableListOf<WalletEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        WalletEntity(
                            id = o.getString("id"),
                            userId = userId,
                            name = o.getString("name"),
                            type = o.getString("type"),
                            openingBalancePoisha = o.optLong("openingBalancePoisha", 0L),
                            colorHex = o.optLong("colorHex", 0xFF0D9488),
                            isDefault = o.optBoolean("isDefault", false),
                            version = o.optLong("version", 1L),
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertWallets(list)
                count += list.size
            }
            root.optJSONArray("transactions")?.let { arr ->
                val list = mutableListOf<TransactionEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        TransactionEntity(
                            id = o.getString("id"),
                            userId = userId,
                            type = o.getString("type"),
                            amountPoisha = o.getLong("amountPoisha"),
                            categoryId = o.getString("categoryId"),
                            walletId = o.getString("walletId"),
                            timestamp = o.getLong("timestamp"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            description = o.optString("description", ""),
                            note = o.optString("note", ""),
                            linkedTransactionId = o.optString("linkedTransactionId").ifBlank { null },
                            occurrenceId = o.optString("occurrenceId").ifBlank { null },
                            version = o.optLong("version", 1L),
                            syncStatus = "PENDING",
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertTransactions(list)
                count += list.size
            }
            root.optJSONArray("budgets")?.let { arr ->
                val list = mutableListOf<BudgetEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        BudgetEntity(
                            id = o.getString("id"),
                            userId = userId,
                            categoryId = o.optString("categoryId").ifBlank { null },
                            limitPoisha = o.getLong("limitPoisha"),
                            year = o.getInt("year"),
                            month = o.getInt("month"),
                            version = o.optLong("version", 1L),
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertBudgets(list)
                count += list.size
            }
            root.optJSONArray("savingsGoals")?.let { arr ->
                val list = mutableListOf<SavingsGoalEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        SavingsGoalEntity(
                            id = o.getString("id"),
                            userId = userId,
                            name = o.getString("name"),
                            targetAmountPoisha = o.getLong("targetAmountPoisha"),
                            currentAmountPoisha = o.optLong("currentAmountPoisha", 0L),
                            targetDateMillis = o.optLong("targetDateMillis", System.currentTimeMillis()),
                            description = o.optString("description", ""),
                            completedNotified = o.optBoolean("completedNotified", false),
                            version = o.optLong("version", 1L),
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertSavingsGoals(list)
                count += list.size
            }
            root.optJSONArray("loans")?.let { arr ->
                val list = mutableListOf<LoanEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        LoanEntity(
                            id = o.getString("id"),
                            userId = userId,
                            type = o.getString("type"),
                            personName = o.getString("personName"),
                            principalPoisha = o.getLong("principalPoisha"),
                            repaidPoisha = o.optLong("repaidPoisha", 0L),
                            dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                            dueDateMillis = o.optLong("dueDateMillis", System.currentTimeMillis()),
                            description = o.optString("description", ""),
                            version = o.optLong("version", 1L),
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertLoans(list)
                count += list.size
            }
            root.optJSONArray("recurringRules")?.let { arr ->
                val list = mutableListOf<RecurringRuleEntity>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        RecurringRuleEntity(
                            id = o.getString("id"),
                            userId = userId,
                            type = o.getString("type"),
                            amountPoisha = o.getLong("amountPoisha"),
                            categoryId = o.getString("categoryId"),
                            walletId = o.getString("walletId"),
                            paymentMethod = o.optString("paymentMethod", "CASH"),
                            description = o.optString("description", ""),
                            frequency = o.getString("frequency"),
                            startDateMillis = o.optLong("startDateMillis", System.currentTimeMillis()),
                            endDateMillis = if (o.has("endDateMillis") && !o.isNull("endDateMillis")) o.getLong("endDateMillis") else null,
                            nextDueDateMillis = o.optLong("nextDueDateMillis", System.currentTimeMillis()),
                            isActive = o.optBoolean("isActive", true),
                            version = o.optLong("version", 1L),
                            isDeleted = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                if (list.isNotEmpty()) dao.upsertRecurringRules(list)
                count += list.size
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSyncQueueSnapshot(userId: String): Int = dao.getPendingSyncCount(userId)

    // --- Sync Queue Serialization ---
    private suspend fun enqueueSync(
        userId: String,
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String,
        version: Long,
        updatedAt: Long
    ) {
        dao.upsertSyncItem(
            SyncQueueEntity(
                id = "${entityType}_${entityId}",
                userId = userId,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = payloadJson,
                version = version,
                updatedAt = updatedAt,
                status = "PENDING"
            )
        )
    }

    private fun transactionToJson(tx: TransactionEntity): String = JSONObject().apply {
        put("id", tx.id)
        put("type", tx.type)
        put("amountPoisha", tx.amountPoisha)
        put("categoryId", tx.categoryId)
        put("walletId", tx.walletId)
        put("timestamp", tx.timestamp)
        put("paymentMethod", tx.paymentMethod)
        put("description", tx.description)
        put("note", tx.note)
        put("linkedTransactionId", tx.linkedTransactionId ?: "")
        put("occurrenceId", tx.occurrenceId ?: "")
        put("version", tx.version)
        put("isDeleted", tx.isDeleted)
        put("createdAt", tx.createdAt)
        put("updatedAt", tx.updatedAt)
    }.toString()

    private fun walletToJson(w: WalletEntity): String = JSONObject().apply {
        put("id", w.id)
        put("name", w.name)
        put("type", w.type)
        put("openingBalancePoisha", w.openingBalancePoisha)
        put("colorHex", w.colorHex)
        put("isDefault", w.isDefault)
        put("version", w.version)
        put("isDeleted", w.isDeleted)
        put("createdAt", w.createdAt)
        put("updatedAt", w.updatedAt)
    }.toString()

    private fun budgetToJson(b: BudgetEntity): String = JSONObject().apply {
        put("id", b.id)
        put("categoryId", b.categoryId ?: "")
        put("limitPoisha", b.limitPoisha)
        put("year", b.year)
        put("month", b.month)
        put("version", b.version)
        put("isDeleted", b.isDeleted)
        put("createdAt", b.createdAt)
        put("updatedAt", b.updatedAt)
    }.toString()

    private fun savingsToJson(g: SavingsGoalEntity): String = JSONObject().apply {
        put("id", g.id)
        put("name", g.name)
        put("targetAmountPoisha", g.targetAmountPoisha)
        put("currentAmountPoisha", g.currentAmountPoisha)
        put("targetDateMillis", g.targetDateMillis)
        put("description", g.description)
        put("completedNotified", g.completedNotified)
        put("version", g.version)
        put("isDeleted", g.isDeleted)
        put("createdAt", g.createdAt)
        put("updatedAt", g.updatedAt)
    }.toString()

    private fun loanToJson(l: LoanEntity): String = JSONObject().apply {
        put("id", l.id)
        put("type", l.type)
        put("personName", l.personName)
        put("principalPoisha", l.principalPoisha)
        put("repaidPoisha", l.repaidPoisha)
        put("dateMillis", l.dateMillis)
        put("dueDateMillis", l.dueDateMillis)
        put("description", l.description)
        put("version", l.version)
        put("isDeleted", l.isDeleted)
        put("createdAt", l.createdAt)
        put("updatedAt", l.updatedAt)
    }.toString()

    private fun recurringToJson(r: RecurringRuleEntity): String = JSONObject().apply {
        put("id", r.id)
        put("type", r.type)
        put("amountPoisha", r.amountPoisha)
        put("categoryId", r.categoryId)
        put("walletId", r.walletId)
        put("paymentMethod", r.paymentMethod)
        put("description", r.description)
        put("frequency", r.frequency)
        put("startDateMillis", r.startDateMillis)
        if (r.endDateMillis != null) put("endDateMillis", r.endDateMillis)
        put("nextDueDateMillis", r.nextDueDateMillis)
        put("isActive", r.isActive)
        put("version", r.version)
        put("isDeleted", r.isDeleted)
        put("createdAt", r.createdAt)
        put("updatedAt", r.updatedAt)
    }.toString()
}
