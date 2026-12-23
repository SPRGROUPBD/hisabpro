package com.example.domain.model

import com.example.core.util.DateUtils
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity

/**
 * Pure, unit-testable accounting engine strictly using integer Poisha (100 Poisha = 1 unit).
 *
 * Rules:
 * - Total Income = sum(INCOME)
 * - Total Expense = sum(EXPENSE) - sum(REFUND) (clamped at 0 per reporting clarity; refund offsets expense)
 * - Overall Balance = Total Opening Wallet Balances + Total Income - Total Expense
 * - Transfers (TRANSFER_OUT / TRANSFER_IN) affect individual wallet balances ONLY and never income/expense.
 * - Savings allocations & Loan principal/repayments are stored in separate tables and never double-counted.
 */
object AccountingCalculator {

    fun totalIncome(transactions: List<TransactionEntity>): Long =
        transactions.asSequence()
            .filter { !it.isDeleted && it.type == TransactionType.INCOME.key }
            .sumOf { it.amountPoisha }

    fun totalGrossExpense(transactions: List<TransactionEntity>): Long =
        transactions.asSequence()
            .filter { !it.isDeleted && it.type == TransactionType.EXPENSE.key }
            .sumOf { it.amountPoisha }

    fun totalRefunds(transactions: List<TransactionEntity>): Long =
        transactions.asSequence()
            .filter { !it.isDeleted && it.type == TransactionType.REFUND.key }
            .sumOf { it.amountPoisha }

    fun netExpense(transactions: List<TransactionEntity>): Long =
        (totalGrossExpense(transactions) - totalRefunds(transactions)).coerceAtLeast(0L)

    fun netCashFlow(transactions: List<TransactionEntity>): Long =
        totalIncome(transactions) - netExpense(transactions)

    fun walletBalance(wallet: WalletEntity, allTransactions: List<TransactionEntity>): Long {
        var balance = wallet.openingBalancePoisha
        for (tx in allTransactions) {
            if (tx.isDeleted || tx.walletId != wallet.id) continue
            balance += when (tx.type) {
                TransactionType.INCOME.key -> tx.amountPoisha
                TransactionType.EXPENSE.key -> -tx.amountPoisha
                TransactionType.TRANSFER_IN.key -> tx.amountPoisha
                TransactionType.TRANSFER_OUT.key -> -tx.amountPoisha
                TransactionType.REFUND.key -> tx.amountPoisha
                else -> 0L
            }
        }
        return balance
    }

    fun totalBalance(wallets: List<WalletEntity>, allTransactions: List<TransactionEntity>): Long {
        val openingTotal = wallets.filter { !it.isDeleted }.sumOf { it.openingBalancePoisha }
        return openingTotal + netCashFlow(allTransactions)
    }

    fun expenseBreakdown(transactions: List<TransactionEntity>): List<CategorySlice> {
        val byCat = linkedMapOf<String, Long>()
        for (tx in transactions) {
            if (tx.isDeleted) continue
            when (tx.type) {
                TransactionType.EXPENSE.key -> {
                    byCat[tx.categoryId] = (byCat[tx.categoryId] ?: 0L) + tx.amountPoisha
                }
                TransactionType.REFUND.key -> {
                    // If refund links to an expense category, reduce it
                    val prev = byCat[tx.categoryId] ?: 0L
                    if (prev > 0L) {
                        byCat[tx.categoryId] = (prev - tx.amountPoisha).coerceAtLeast(0L)
                    }
                }
            }
        }
        val filtered = byCat.filterValues { it > 0L }
        val total = filtered.values.sum()
        if (total <= 0L) return emptyList()
        return filtered.entries
            .sortedByDescending { it.value }
            .map { (catId, amt) ->
                CategorySlice(
                    categoryId = catId,
                    amountPoisha = amt,
                    percentage = amt.toFloat() / total.toFloat()
                )
            }
    }

    fun expenseForCategoryInMonth(
        transactions: List<TransactionEntity>,
        categoryId: String?,
        year: Int,
        month: Int
    ): Long {
        val (start, end) = DateUtils.monthRangeMillis(year, month)
        val monthTxs = transactions.filter {
            !it.isDeleted && it.timestamp in start..end &&
                (categoryId == null || it.categoryId == categoryId)
        }
        return netExpense(monthTxs)
    }

    fun dailyTotalsMap(transactions: List<TransactionEntity>): Map<String, DayTotals> {
        val map = linkedMapOf<String, Pair<Long, Long>>()
        for (tx in transactions) {
            if (tx.isDeleted) continue
            val key = DateUtils.dayKey(tx.timestamp)
            val (inc, exp) = map[key] ?: (0L to 0L)
            map[key] = when (tx.type) {
                TransactionType.INCOME.key -> (inc + tx.amountPoisha) to exp
                TransactionType.EXPENSE.key -> inc to (exp + tx.amountPoisha)
                TransactionType.REFUND.key -> inc to (exp - tx.amountPoisha).coerceAtLeast(0L)
                else -> inc to exp
            }
        }
        return map.mapValues { (_, pair) -> DayTotals(pair.first, pair.second) }
    }

    /**
     * Last-write-wins conflict resolution using record version first, then updatedAt timestamp.
     * Returns true if `incoming` should replace `local`.
     */
    fun shouldAcceptRemote(
        localVersion: Long,
        localUpdatedAt: Long,
        remoteVersion: Long,
        remoteUpdatedAt: Long
    ): Boolean {
        if (remoteVersion > localVersion) return true
        if (remoteVersion == localVersion && remoteUpdatedAt > localUpdatedAt) return true
        return false
    }
}
