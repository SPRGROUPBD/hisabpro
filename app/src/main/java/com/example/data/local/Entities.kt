package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val name: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallets",
    indices = [Index(value = ["userId"])]
)
data class WalletEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val type: String, // CASH, BANK, BKASH, NAGAD, ROCKET, CUSTOM
    val openingBalancePoisha: Long = 0L,
    val colorHex: Long = 0xFF0D9488,
    val isDefault: Boolean = false,
    val version: Long = 1L,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["userId"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val nameKey: String,
    val type: String, // INCOME, EXPENSE, SYSTEM
    val iconKey: String,
    val colorHex: Long,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["userId", "timestamp"]),
        Index(value = ["userId", "walletId"]),
        Index(value = ["userId", "categoryId"]),
        Index(value = ["occurrenceId"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // INCOME, EXPENSE, TRANSFER_OUT, TRANSFER_IN, REFUND
    val amountPoisha: Long,
    val categoryId: String,
    val walletId: String,
    val timestamp: Long,
    val paymentMethod: String, // CASH, MOBILE_BANKING, BANK_TRANSFER, CARD, ONLINE, OTHER
    val description: String,
    val note: String = "",
    val linkedTransactionId: String? = null, // links TRANSFER_OUT <-> TRANSFER_IN or REFUND -> original tx
    val occurrenceId: String? = null, // idempotent unique key for recurring transactions
    val version: Long = 1L,
    val syncStatus: String = "PENDING", // PENDING, SYNCED
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["userId", "year", "month"])]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val categoryId: String?, // null = overall monthly budget
    val limitPoisha: Long,
    val year: Int,
    val month: Int,
    val version: Long = 1L,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budget_alerts",
    indices = [Index(value = ["userId", "budgetId", "periodKey", "threshold"], unique = true)]
)
data class BudgetAlertEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val budgetId: String,
    val periodKey: String, // e.g., 2026-12
    val threshold: Int, // 70, 90, 100
    val triggeredAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_goals",
    indices = [Index(value = ["userId"])]
)
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val targetAmountPoisha: Long,
    val currentAmountPoisha: Long = 0L,
    val targetDateMillis: Long,
    val description: String = "",
    val completedNotified: Boolean = false,
    val version: Long = 1L,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_allocations",
    indices = [Index(value = ["userId", "goalId"])]
)
data class SavingsAllocationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val goalId: String,
    val amountPoisha: Long, // positive = deposit, negative = withdraw
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loans",
    indices = [Index(value = ["userId"])]
)
data class LoanEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // LENT, BORROWED
    val personName: String,
    val principalPoisha: Long,
    val repaidPoisha: Long = 0L,
    val dateMillis: Long,
    val dueDateMillis: Long,
    val description: String = "",
    val version: Long = 1L,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loan_payments",
    indices = [Index(value = ["userId", "loanId"])]
)
data class LoanPaymentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val loanId: String,
    val amountPoisha: Long,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_rules",
    indices = [Index(value = ["userId"])]
)
data class RecurringRuleEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // INCOME, EXPENSE
    val amountPoisha: Long,
    val categoryId: String,
    val walletId: String,
    val paymentMethod: String,
    val description: String,
    val frequency: String, // DAILY, WEEKLY, MONTHLY, YEARLY
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val nextDueDateMillis: Long,
    val isActive: Boolean = true,
    val version: Long = 1L,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["userId", "status"])]
)
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val entityType: String, // transaction, wallet, budget, savingsGoal, loan, recurring
    val entityId: String,
    val operation: String, // UPSERT, DELETE
    val payloadJson: String,
    val version: Long,
    val updatedAt: Long,
    val status: String = "PENDING", // PENDING, SYNCED
    val retryCount: Int = 0
)
