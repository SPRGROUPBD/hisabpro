package com.example.domain.model

enum class TransactionType(val key: String) {
    INCOME("INCOME"),
    EXPENSE("EXPENSE"),
    TRANSFER_OUT("TRANSFER_OUT"),
    TRANSFER_IN("TRANSFER_IN"),
    REFUND("REFUND");

    companion object {
        fun fromKey(key: String): TransactionType =
            entries.firstOrNull { it.key == key } ?: EXPENSE
    }
}

enum class WalletType(val key: String) {
    CASH("CASH"),
    BANK("BANK"),
    BKASH("BKASH"),
    NAGAD("NAGAD"),
    ROCKET("ROCKET"),
    CUSTOM("CUSTOM");

    companion object {
        fun fromKey(key: String): WalletType =
            entries.firstOrNull { it.key == key } ?: CUSTOM
    }
}

enum class PaymentMethod(val key: String) {
    CASH("CASH"),
    MOBILE_BANKING("MOBILE_BANKING"),
    BANK_TRANSFER("BANK_TRANSFER"),
    CARD("CARD"),
    ONLINE("ONLINE"),
    OTHER("OTHER");

    companion object {
        fun fromKey(key: String): PaymentMethod =
            entries.firstOrNull { it.key == key } ?: CASH
    }
}

enum class RecurrenceFrequency(val key: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    YEARLY("YEARLY");

    companion object {
        fun fromKey(key: String): RecurrenceFrequency =
            entries.firstOrNull { it.key == key } ?: MONTHLY
    }
}

enum class LoanType(val key: String) {
    LENT("LENT"),
    BORROWED("BORROWED");

    companion object {
        fun fromKey(key: String): LoanType =
            entries.firstOrNull { it.key == key } ?: LENT
    }
}

enum class ReportPeriod(val key: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    YEARLY("YEARLY"),
    CUSTOM("CUSTOM")
}

enum class ThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class TransactionSort(val key: String) {
    DATE_DESC("DATE_DESC"),
    DATE_ASC("DATE_ASC"),
    AMOUNT_DESC("AMOUNT_DESC"),
    AMOUNT_ASC("AMOUNT_ASC")
}

data class CategorySlice(
    val categoryId: String,
    val amountPoisha: Long,
    val percentage: Float
)

data class MonthlyChartPoint(
    val year: Int,
    val month: Int,
    val incomePoisha: Long,
    val expensePoisha: Long,
    val savingsPoisha: Long
)

data class DayTotals(
    val incomePoisha: Long,
    val expensePoisha: Long
) {
    val netPoisha: Long get() = incomePoisha - expensePoisha
}

data class SyncSummary(
    val pendingCount: Int = 0,
    val lastSyncTime: Long = 0L
)

data class BudgetStatus(
    val budgetId: String,
    val categoryId: String?,
    val limitPoisha: Long,
    val usedPoisha: Long,
    val year: Int,
    val month: Int
) {
    val remainingPoisha: Long get() = limitPoisha - usedPoisha
    val ratio: Float get() = if (limitPoisha > 0L) usedPoisha.toFloat() / limitPoisha.toFloat() else 0f
    val triggeredThreshold: Int?
        get() = when {
            ratio >= 1.0f -> 100
            ratio >= 0.9f -> 90
            ratio >= 0.7f -> 70
            else -> null
        }
}
