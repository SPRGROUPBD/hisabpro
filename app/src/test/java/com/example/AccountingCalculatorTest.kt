package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.util.AppCurrency
import com.example.core.util.MoneyUtils
import com.example.core.util.SecurityUtils
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.BudgetStatus
import com.example.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingCalculatorTest {

    private val cash = WalletEntity("w_cash", "u1", "Cash", "CASH", openingBalancePoisha = 100_000L) // 1000.00
    private val bkash = WalletEntity("w_bkash", "u1", "bKash", "BKASH", openingBalancePoisha = 50_000L) // 500.00

    private fun tx(
        id: String,
        type: TransactionType,
        poisha: Long,
        walletId: String = "w_cash",
        cat: String = "exp_food",
        deleted: Boolean = false
    ) = TransactionEntity(
        id = id,
        userId = "u1",
        type = type.key,
        amountPoisha = poisha,
        categoryId = cat,
        walletId = walletId,
        timestamp = 1_700_000_000_000L,
        paymentMethod = "CASH",
        description = id,
        isDeleted = deleted
    )

    @Test
    fun incomeExpenseAndBalanceCalculationsUseExactPoisha() {
        val list = listOf(
            tx("1", TransactionType.INCOME, 500_050L, cat = "inc_salary"),
            tx("2", TransactionType.EXPENSE, 120_025L, cat = "exp_food"),
            tx("3", TransactionType.EXPENSE, 80_000L, cat = "exp_grocery"),
            tx("4", TransactionType.REFUND, 20_025L, cat = "exp_food"),
            tx("5", TransactionType.EXPENSE, 999_999L, deleted = true)
        )
        assertEquals(500_050L, AccountingCalculator.totalIncome(list))
        assertEquals(180_000L, AccountingCalculator.netExpense(list))
        assertEquals(320_050L, AccountingCalculator.netCashFlow(list))
        // Opening 1500.00 + net 3200.50 = 4700.50
        assertEquals(470_050L, AccountingCalculator.totalBalance(listOf(cash, bkash), list))
    }

    @Test
    fun transfersUpdateWalletsWithoutAffectingIncomeOrExpense() {
        val list = listOf(
            tx("t_out", TransactionType.TRANSFER_OUT, 30_000L, walletId = "w_cash", cat = "sys_transfer"),
            tx("t_in", TransactionType.TRANSFER_IN, 30_000L, walletId = "w_bkash", cat = "sys_transfer")
        )
        assertEquals(0L, AccountingCalculator.totalIncome(list))
        assertEquals(0L, AccountingCalculator.netExpense(list))
        assertEquals(70_000L, AccountingCalculator.walletBalance(cash, list))
        assertEquals(80_000L, AccountingCalculator.walletBalance(bkash, list))
        assertEquals(150_000L, AccountingCalculator.totalBalance(listOf(cash, bkash), list))
    }

    @Test
    fun budgetThresholdsDetect70_90_100() {
        assertNull(BudgetStatus("b1", null, 100_000L, 69_999L, 2026, 12).triggeredThreshold)
        assertEquals(70, BudgetStatus("b1", null, 100_000L, 70_000L, 2026, 12).triggeredThreshold)
        assertEquals(90, BudgetStatus("b1", null, 100_000L, 90_000L, 2026, 12).triggeredThreshold)
        assertEquals(100, BudgetStatus("b1", null, 100_000L, 105_000L, 2026, 12).triggeredThreshold)
    }

    @Test
    fun conflictResolutionPrefersHigherVersionThenNewerTimestamp() {
        assertTrue(AccountingCalculator.shouldAcceptRemote(1, 500, 2, 100))
        assertFalse(AccountingCalculator.shouldAcceptRemote(2, 100, 1, 900))
        assertTrue(AccountingCalculator.shouldAcceptRemote(2, 100, 2, 200))
        assertFalse(AccountingCalculator.shouldAcceptRemote(2, 200, 2, 200))
    }

    @Test
    fun moneyUtilsParsesBengaliAndEnglishDigitsWithoutRoundingErrors() {
        assertEquals(123456L, MoneyUtils.parseToPoisha("1234.56"))
        assertEquals(123450L, MoneyUtils.parseToPoisha("১,২৩৪.৫"))
        assertNull(MoneyUtils.parseToPoisha("abc"))
        assertEquals("৳1,23,456", MoneyUtils.formatPoisha(12_345_600L, AppCurrency.BDT, AppLanguage.ENGLISH))
        assertEquals("৳১,২৩৪.৫০", MoneyUtils.formatPoisha(123_450L, AppCurrency.BDT, AppLanguage.BENGALI))
    }

    @Test
    fun saltedPasswordAndPinHashingVerifiesSecurely() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashSecret("1234", salt)
        assertNotNull(hash)
        assertTrue(SecurityUtils.verifySecret("1234", salt, hash))
        assertFalse(SecurityUtils.verifySecret("4321", salt, hash))
        assertTrue(SecurityUtils.isValidEmail("user@hisabpro.app"))
        assertFalse(SecurityUtils.isValidEmail("not-an-email"))
    }
}
