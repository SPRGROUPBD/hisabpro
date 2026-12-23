package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HisabProDao {
    // Users
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserProfileEntity?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserById(uid: String): UserProfileEntity?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserProfileEntity)

    @Update
    suspend fun updateUser(user: UserProfileEntity)

    @Query("DELETE FROM users WHERE uid = :uid")
    suspend fun deleteUserRow(uid: String)

    // Wallets
    @Query("SELECT * FROM wallets WHERE userId = :userId AND isDeleted = 0 ORDER BY isDefault DESC, createdAt ASC")
    fun observeWallets(userId: String): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets WHERE userId = :userId AND isDeleted = 0 ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getWallets(userId: String): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE userId = :userId")
    suspend fun getAllWalletsIncludingDeleted(userId: String): List<WalletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallets(wallets: List<WalletEntity>)

    // Categories
    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY sortOrder ASC")
    fun observeCategories(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY sortOrder ASC")
    suspend fun getCategories(userId: String): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    // Transactions
    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 ORDER BY timestamp DESC, createdAt DESC")
    fun observeTransactions(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND isDeleted = 0 ORDER BY timestamp DESC, createdAt DESC")
    suspend fun getTransactions(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE userId = :userId")
    suspend fun getAllTransactionsIncludingDeleted(userId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getTransactionById(userId: String, id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE occurrenceId = :occurrenceId LIMIT 1")
    suspend fun getTransactionByOccurrenceId(occurrenceId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(transactions: List<TransactionEntity>)

    // Budgets
    @Query("SELECT * FROM budgets WHERE userId = :userId AND isDeleted = 0 ORDER BY year DESC, month DESC, categoryId ASC")
    fun observeBudgets(userId: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE userId = :userId AND isDeleted = 0")
    suspend fun getBudgets(userId: String): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgets(budgets: List<BudgetEntity>)

    // Budget Alerts (deduplication)
    @Query("SELECT COUNT(*) FROM budget_alerts WHERE userId = :userId AND budgetId = :budgetId AND periodKey = :periodKey AND threshold = :threshold")
    suspend fun countBudgetAlert(userId: String, budgetId: String, periodKey: String, threshold: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBudgetAlert(alert: BudgetAlertEntity): Long

    @Query("SELECT * FROM budget_alerts WHERE userId = :userId ORDER BY triggeredAt DESC")
    fun observeBudgetAlerts(userId: String): Flow<List<BudgetAlertEntity>>

    // Savings Goals & Allocations
    @Query("SELECT * FROM savings_goals WHERE userId = :userId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeSavingsGoals(userId: String): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE userId = :userId AND isDeleted = 0")
    suspend fun getSavingsGoals(userId: String): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getSavingsGoalById(userId: String, id: String): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavingsGoals(goals: List<SavingsGoalEntity>)

    @Query("SELECT * FROM savings_allocations WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeSavingsAllocations(userId: String): Flow<List<SavingsAllocationEntity>>

    @Query("SELECT * FROM savings_allocations WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getSavingsAllocations(userId: String): List<SavingsAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsAllocation(allocation: SavingsAllocationEntity)

    // Loans & Payments
    @Query("SELECT * FROM loans WHERE userId = :userId AND isDeleted = 0 ORDER BY dueDateMillis ASC")
    fun observeLoans(userId: String): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE userId = :userId AND isDeleted = 0")
    suspend fun getLoans(userId: String): List<LoanEntity>

    @Query("SELECT * FROM loans WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getLoanById(userId: String, id: String): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoan(loan: LoanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLoans(loans: List<LoanEntity>)

    @Query("SELECT * FROM loan_payments WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeLoanPayments(userId: String): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM loan_payments WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getLoanPayments(userId: String): List<LoanPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayment(payment: LoanPaymentEntity)

    // Recurring Rules
    @Query("SELECT * FROM recurring_rules WHERE userId = :userId AND isDeleted = 0 ORDER BY nextDueDateMillis ASC")
    fun observeRecurringRules(userId: String): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules WHERE userId = :userId AND isDeleted = 0")
    suspend fun getRecurringRules(userId: String): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRule(rule: RecurringRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRules(rules: List<RecurringRuleEntity>)

    // Sync Queue
    @Query("SELECT * FROM sync_queue WHERE userId = :userId AND status = 'PENDING' ORDER BY updatedAt ASC")
    fun observePendingSync(userId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE userId = :userId AND status = 'PENDING'")
    fun observePendingSyncCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE userId = :userId AND status = 'PENDING'")
    suspend fun getPendingSyncCount(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncItem(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = 'SYNCED' WHERE userId = :userId AND status = 'PENDING'")
    suspend fun markAllSynced(userId: String)

    // Purge user data on Account Deletion
    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteTransactionsForUser(userId: String)

    @Query("DELETE FROM wallets WHERE userId = :userId")
    suspend fun deleteWalletsForUser(userId: String)

    @Query("DELETE FROM categories WHERE userId = :userId")
    suspend fun deleteCategoriesForUser(userId: String)

    @Query("DELETE FROM budgets WHERE userId = :userId")
    suspend fun deleteBudgetsForUser(userId: String)

    @Query("DELETE FROM budget_alerts WHERE userId = :userId")
    suspend fun deleteBudgetAlertsForUser(userId: String)

    @Query("DELETE FROM savings_goals WHERE userId = :userId")
    suspend fun deleteSavingsGoalsForUser(userId: String)

    @Query("DELETE FROM savings_allocations WHERE userId = :userId")
    suspend fun deleteSavingsAllocationsForUser(userId: String)

    @Query("DELETE FROM loans WHERE userId = :userId")
    suspend fun deleteLoansForUser(userId: String)

    @Query("DELETE FROM loan_payments WHERE userId = :userId")
    suspend fun deleteLoanPaymentsForUser(userId: String)

    @Query("DELETE FROM recurring_rules WHERE userId = :userId")
    suspend fun deleteRecurringRulesForUser(userId: String)

    @Query("DELETE FROM sync_queue WHERE userId = :userId")
    suspend fun deleteSyncQueueForUser(userId: String)

    @Transaction
    suspend fun purgeUserAccount(uid: String) {
        deleteTransactionsForUser(uid)
        deleteWalletsForUser(uid)
        deleteCategoriesForUser(uid)
        deleteBudgetsForUser(uid)
        deleteBudgetAlertsForUser(uid)
        deleteSavingsGoalsForUser(uid)
        deleteSavingsAllocationsForUser(uid)
        deleteLoansForUser(uid)
        deleteLoanPaymentsForUser(uid)
        deleteRecurringRulesForUser(uid)
        deleteSyncQueueForUser(uid)
        deleteUserRow(uid)
    }

    @Transaction
    suspend fun insertTransferAtomically(
        outTx: TransactionEntity,
        inTx: TransactionEntity,
        outSync: SyncQueueEntity,
        inSync: SyncQueueEntity
    ) {
        upsertTransaction(outTx)
        upsertTransaction(inTx)
        upsertSyncItem(outSync)
        upsertSyncItem(inSync)
    }
}
