package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.util.AppCurrency
import com.example.core.util.ExportHelper
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ExportFormatTest {

    private val wallets = listOf(WalletEntity("w1", "u1", "Cash", "CASH", 0L))
    private val txs = listOf(
        TransactionEntity(
            id = "tx_1",
            userId = "u1",
            type = "EXPENSE",
            amountPoisha = 25050L,
            categoryId = "exp_food",
            walletId = "w1",
            timestamp = 1_700_000_000_000L,
            paymentMethod = "CASH",
            description = "Lunch, Dhaka"
        )
    )

    @Test
    fun csvContainsUtf8BomAndEscapedValues() {
        val csv = ExportHelper.buildCsvContent(txs, wallets, AppCurrency.BDT, EnglishStrings)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Lunch, Dhaka\""))
        assertTrue(csv.contains("250.50"))
    }

    @Test
    fun xlsxGeneratesValidOoxmlZipArchive() {
        val bytes = ExportHelper.buildXlsxBytes(txs, wallets, AppCurrency.BDT, EnglishStrings)
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.contains("[Content_Types].xml"))
        assertTrue(entries.contains("xl/workbook.xml"))
        assertTrue(entries.contains("xl/worksheets/sheet1.xml"))
    }
}
