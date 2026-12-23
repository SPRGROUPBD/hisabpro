package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.util.AppCurrency
import com.example.core.util.DateUtils
import com.example.core.util.SecurityUtils
import com.example.data.local.AppSettings
import com.example.data.local.BudgetAlertEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.LoanPaymentEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SavingsAllocationEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WalletEntity
import com.example.data.repository.HisabProRepository
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HisabUiState(
    val settings: AppSettings = AppSettings(),
    val user: UserProfileEntity? = null,
    val isLocked: Boolean = false,
    val isInitialized: Boolean = false,
    val selectedYear: Int = DateUtils.currentYearMonth().first,
    val selectedMonth: Int = DateUtils.currentYearMonth().second,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetAlerts: List<BudgetAlertEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsAllocations: List<SavingsAllocationEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val pendingSyncCount: Int = 0
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class AuthError(val code: String) : UiEvent
    data object AuthSuccess : UiEvent
    data object ResetSuccess : UiEvent
}

private data class UserDataBundle(
    val user: UserProfileEntity? = null,
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetAlerts: List<BudgetAlertEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val savingsAllocations: List<SavingsAllocationEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val recurringRules: List<RecurringRuleEntity> = emptyList(),
    val pendingSyncCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class HisabProViewModel(
    val repository: HisabProRepository
) : ViewModel() {

    private val _selectedMonthYear = MutableStateFlow(DateUtils.currentYearMonth())
    private val _isLocked = MutableStateFlow(false)
    private var lockCheckedOnBoot = false

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val userDataFlow = settings
        .map { it.activeUserId }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid == null) {
                flowOf(UserDataBundle())
            } else {
                // Process any due recurring rules once when user session activates
                viewModelScope.launch {
                    repository.ensureDefaultsSeeded(uid)
                    repository.processDueRecurringRules(uid)
                }
                val part1 = combine(
                    repository.observeUser(uid),
                    repository.observeWallets(uid),
                    repository.observeCategories(uid),
                    repository.observeTransactions(uid)
                ) { user, wallets, cats, txs ->
                    Quad(user, wallets, cats, txs)
                }
                val part2 = combine(
                    repository.observeBudgets(uid),
                    repository.observeBudgetAlerts(uid),
                    repository.observeSavingsGoals(uid),
                    repository.observeSavingsAllocations(uid)
                ) { budgets, alerts, goals, allocs ->
                    Quad(budgets, alerts, goals, allocs)
                }
                val part3 = combine(
                    repository.observeLoans(uid),
                    repository.observeLoanPayments(uid),
                    repository.observeRecurringRules(uid),
                    repository.observePendingSyncCount(uid)
                ) { loans, payments, rules, pending ->
                    Quad(loans, payments, rules, pending)
                }
                combine(part1, part2, part3) { p1, p2, p3 ->
                    UserDataBundle(
                        user = p1.first,
                        wallets = p1.second,
                        categories = p1.third,
                        transactions = p1.fourth,
                        budgets = p2.first,
                        budgetAlerts = p2.second,
                        savingsGoals = p2.third,
                        savingsAllocations = p2.fourth,
                        loans = p3.first,
                        loanPayments = p3.second,
                        recurringRules = p3.third,
                        pendingSyncCount = p3.fourth
                    )
                }
            }
        }

    val uiState: StateFlow<HisabUiState> = combine(
        repository.settingsFlow,
        userDataFlow,
        _selectedMonthYear,
        _isLocked
    ) { currentSettings, bundle, ym, locked ->
        if (!lockCheckedOnBoot && currentSettings.activeUserId != null) {
            lockCheckedOnBoot = true
            if (currentSettings.isPinEnabled || currentSettings.biometricEnabled) {
                _isLocked.value = true
            }
        }
        HisabUiState(
            settings = currentSettings,
            user = bundle.user,
            isLocked = locked && currentSettings.activeUserId != null && (currentSettings.isPinEnabled || currentSettings.biometricEnabled),
            isInitialized = true,
            selectedYear = ym.first,
            selectedMonth = ym.second,
            wallets = bundle.wallets,
            categories = bundle.categories,
            transactions = bundle.transactions,
            budgets = bundle.budgets,
            budgetAlerts = bundle.budgetAlerts,
            savingsGoals = bundle.savingsGoals,
            savingsAllocations = bundle.savingsAllocations,
            loans = bundle.loans,
            loanPayments = bundle.loanPayments,
            recurringRules = bundle.recurringRules,
            pendingSyncCount = bundle.pendingSyncCount
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HisabUiState())

    // Month navigation
    fun selectPreviousMonth() {
        val (y, m) = _selectedMonthYear.value
        _selectedMonthYear.value = DateUtils.previousMonth(y, m)
    }

    fun selectNextMonth() {
        val (y, m) = _selectedMonthYear.value
        _selectedMonthYear.value = DateUtils.nextMonth(y, m)
    }

    fun selectMonth(year: Int, month: Int) {
        _selectedMonthYear.value = year to month
    }

    // Auth
    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            val res = repository.registerUser(name, email, password)
            res.onSuccess {
                _isLocked.value = false
                lockCheckedOnBoot = true
                _events.tryEmit(UiEvent.AuthSuccess)
            }.onFailure { err ->
                _events.tryEmit(UiEvent.AuthError(err.message ?: "AUTH_FAILED"))
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            val res = repository.loginUser(email, password)
            res.onSuccess {
                _isLocked.value = false
                lockCheckedOnBoot = true
                _events.tryEmit(UiEvent.AuthSuccess)
            }.onFailure { err ->
                _events.tryEmit(UiEvent.AuthError(err.message ?: "AUTH_FAILED"))
            }
        }
    }

    fun resetPassword(email: String, newPassword: String) {
        viewModelScope.launch {
            val res = repository.resetPassword(email, newPassword)
            res.onSuccess {
                _events.tryEmit(UiEvent.ResetSuccess)
            }.onFailure { err ->
                _events.tryEmit(UiEvent.AuthError(err.message ?: "ACCOUNT_NOT_FOUND"))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _isLocked.value = false
        }
    }

    fun deleteAccount() {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteAccount(uid)
            _isLocked.value = false
        }
    }

    // PIN / Biometric lock
    fun unlockApp() {
        _isLocked.value = false
    }

    fun verifyPin(pin: String): Boolean {
        val s = uiState.value.settings
        val hash = s.pinHash ?: return true
        val salt = s.pinSalt ?: return true
        val ok = SecurityUtils.verifySecret(pin, salt, hash)
        if (ok) _isLocked.value = false
        return ok
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            repository.settingsStore.setPin(pin)
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            repository.settingsStore.clearPin()
            _isLocked.value = false
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsStore.setBiometricEnabled(enabled)
        }
    }

    // Preferences
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.settingsStore.setLanguage(language) }
    }

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch { repository.settingsStore.setCurrency(currency) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.settingsStore.setThemeMode(mode) }
    }

    fun setNotifBudget(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setNotifBudget(enabled) }
    }

    fun setNotifRecurring(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setNotifRecurring(enabled) }
    }

    fun setNotifSavings(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setNotifSavingsGoal(enabled) }
    }

    fun setNotifMonthly(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setNotifMonthlySummary(enabled) }
    }

    // Transactions
    fun saveTransaction(
        existingId: String? = null,
        type: TransactionType,
        amountPoisha: Long,
        categoryId: String,
        walletId: String,
        timestamp: Long,
        paymentMethod: String,
        description: String,
        note: String,
        linkedTransactionId: String? = null
    ) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val res = repository.saveTransaction(
                userId = uid,
                existingId = existingId,
                type = type,
                amountPoisha = amountPoisha,
                categoryId = categoryId,
                walletId = walletId,
                timestamp = timestamp,
                paymentMethod = paymentMethod,
                description = description,
                note = note,
                linkedTransactionId = linkedTransactionId
            )
            res.onSuccess {
                _events.tryEmit(UiEvent.ShowMessage("SAVED"))
            }.onFailure {
                _events.tryEmit(UiEvent.ShowMessage(it.message ?: "ERROR", isError = true))
            }
        }
    }

    fun deleteTransaction(txId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteTransaction(uid, txId)
            _events.tryEmit(UiEvent.ShowMessage("DELETED"))
        }
    }

    fun createTransfer(
        fromWalletId: String,
        toWalletId: String,
        amountPoisha: Long,
        timestamp: Long,
        description: String,
        note: String
    ) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val res = repository.createTransfer(uid, fromWalletId, toWalletId, amountPoisha, timestamp, description, note)
            res.onSuccess {
                _events.tryEmit(UiEvent.ShowMessage("SAVED"))
            }.onFailure {
                _events.tryEmit(UiEvent.ShowMessage(it.message ?: "ERROR", isError = true))
            }
        }
    }

    // Wallets
    fun saveWallet(
        existingId: String? = null,
        name: String,
        type: String,
        openingBalancePoisha: Long,
        colorHex: Long
    ) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.saveWallet(uid, existingId, name, type, openingBalancePoisha, colorHex)
            _events.tryEmit(UiEvent.ShowMessage("SAVED"))
        }
    }

    fun deleteWallet(walletId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val res = repository.deleteWallet(uid, walletId)
            res.onSuccess {
                _events.tryEmit(UiEvent.ShowMessage("DELETED"))
            }.onFailure {
                _events.tryEmit(UiEvent.ShowMessage(it.message ?: "LAST_WALLET", isError = true))
            }
        }
    }

    // Budgets
    fun saveBudget(existingId: String? = null, categoryId: String?, limitPoisha: Long, year: Int, month: Int) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.saveBudget(uid, existingId, categoryId, limitPoisha, year, month)
            _events.tryEmit(UiEvent.ShowMessage("SAVED"))
        }
    }

    fun deleteBudget(budgetId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteBudget(uid, budgetId)
            _events.tryEmit(UiEvent.ShowMessage("DELETED"))
        }
    }

    // Savings Goals
    fun saveSavingsGoal(
        existingId: String? = null,
        name: String,
        targetAmountPoisha: Long,
        targetDateMillis: Long,
        description: String
    ) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.saveSavingsGoal(uid, existingId, name, targetAmountPoisha, targetDateMillis, description)
            _events.tryEmit(UiEvent.ShowMessage("SAVED"))
        }
    }

    fun allocateSavings(goalId: String, deltaPoisha: Long, note: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val res = repository.allocateToSavingsGoal(uid, goalId, deltaPoisha, note)
            res.onSuccess { _events.tryEmit(UiEvent.ShowMessage("SAVED")) }
                .onFailure { _events.tryEmit(UiEvent.ShowMessage(it.message ?: "ERROR", isError = true)) }
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteSavingsGoal(uid, goalId)
            _events.tryEmit(UiEvent.ShowMessage("DELETED"))
        }
    }

    // Loans
    fun saveLoan(
        type: String,
        personName: String,
        principalPoisha: Long,
        dateMillis: Long,
        dueDateMillis: Long,
        description: String
    ) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.saveLoan(uid, type, personName, principalPoisha, dateMillis, dueDateMillis, description)
            _events.tryEmit(UiEvent.ShowMessage("SAVED"))
        }
    }

    fun recordRepayment(loanId: String, amountPoisha: Long, note: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val res = repository.recordLoanRepayment(uid, loanId, amountPoisha, note)
            res.onSuccess { _events.tryEmit(UiEvent.ShowMessage("SAVED")) }
                .onFailure { _events.tryEmit(UiEvent.ShowMessage(it.message ?: "ERROR", isError = true)) }
        }
    }

    fun deleteLoan(loanId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteLoan(uid, loanId)
            _events.tryEmit(UiEvent.ShowMessage("DELETED"))
        }
    }

    // Recurring
    fun saveRecurring(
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
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.saveRecurringRule(
                uid, existingId, type, amountPoisha, categoryId, walletId,
                paymentMethod, description, frequency, startDateMillis, endDateMillis, isActive
            )
            _events.tryEmit(UiEvent.ShowMessage("SAVED"))
        }
    }

    fun toggleRecurringActive(ruleId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch { repository.toggleRecurringActive(uid, ruleId) }
    }

    fun deleteRecurring(ruleId: String) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            repository.deleteRecurringRule(uid, ruleId)
            _events.tryEmit(UiEvent.ShowMessage("DELETED"))
        }
    }

    fun processDueRecurringNow(onResult: (Int) -> Unit) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val count = repository.processDueRecurringRules(uid)
            onResult(count)
        }
    }

    suspend fun exportBackupJson(): String? {
        val uid = uiState.value.user?.uid ?: return null
        return repository.exportBackupJson(uid)
    }

    suspend fun restoreBackupJson(json: String): Result<Int> {
        val uid = uiState.value.user?.uid ?: return Result.failure(IllegalStateException("NO_USER"))
        return repository.restoreBackupJson(uid, json)
    }

    fun checkSyncStatus(onChecked: (Int) -> Unit) {
        val uid = uiState.value.user?.uid ?: return
        viewModelScope.launch {
            val pending = repository.getSyncQueueSnapshot(uid)
            onChecked(pending)
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
