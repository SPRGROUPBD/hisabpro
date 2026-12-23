package com.example.core.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.i18n.HisabStrings
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletEntity
import com.example.domain.model.AccountingCalculator
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportHelper {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun buildCsvContent(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        currency: AppCurrency,
        strings: HisabStrings
    ): String {
        val walletMap = wallets.associateBy { it.id }
        val sb = StringBuilder()
        // UTF-8 BOM ensures Bengali text renders cleanly inside Excel
        sb.append('\uFEFF')
        sb.append("Date,Type,Category,Wallet,Payment Method,Amount (${currency.code}),Description,Note,ID\n")
        for (tx in transactions) {
            val date = csvEscape(DateUtils.formatDateTime(tx.timestamp, strings))
            val type = csvEscape(tx.type)
            val cat = csvEscape(strings.categoryName(tx.categoryId))
            val wallet = csvEscape(walletMap[tx.walletId]?.name ?: tx.walletId)
            val method = csvEscape(strings.paymentMethodName(tx.paymentMethod))
            val amt = MoneyUtils.formatPlainAmount(tx.amountPoisha)
            val desc = csvEscape(tx.description)
            val note = csvEscape(tx.note)
            sb.append("$date,$type,$cat,$wallet,$method,$amt,$desc,$note,${csvEscape(tx.id)}\n")
        }
        return sb.toString()
    }

    fun exportCsv(
        context: Context,
        title: String,
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        currency: AppCurrency,
        strings: HisabStrings
    ): File {
        val file = File(exportsDir(context), "${sanitizeFileName(title)}.csv")
        file.writeText(buildCsvContent(transactions, wallets, currency, strings), Charsets.UTF_8)
        return file
    }

    fun exportPdf(
        context: Context,
        title: String,
        periodLabel: String,
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        currency: AppCurrency,
        strings: HisabStrings
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val walletMap = wallets.associateBy { it.id }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D9488")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val incomePaint = Paint(bodyPaint).apply { color = Color.parseColor("#16A34A") }
        val expensePaint = Paint(bodyPaint).apply { color = Color.parseColor("#EF4444") }

        val income = AccountingCalculator.totalIncome(transactions)
        val expense = AccountingCalculator.netExpense(transactions)
        val net = income - expense

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = 48f

        fun drawTableHeader() {
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
            canvas.drawText(strings.date, margin, y, headerPaint)
            canvas.drawText(strings.category, margin + 100f, y, headerPaint)
            canvas.drawText(strings.wallet, margin + 215f, y, headerPaint)
            canvas.drawText(strings.description, margin + 300f, y, headerPaint)
            canvas.drawText(strings.amount, pageWidth - margin - 70f, y, headerPaint)
            y += 7f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
        }

        // First page header
        canvas.drawText("HisabPro — $title", margin, y, titlePaint)
        y += 18f
        canvas.drawText(periodLabel, margin, y, subtitlePaint)
        y += 22f

        val incStr = "${strings.totalIncome}: ${MoneyUtils.formatPoisha(income, currency, strings.language)}"
        val expStr = "${strings.totalExpense}: ${MoneyUtils.formatPoisha(expense, currency, strings.language)}"
        val netStr = "${strings.netBalance}: ${MoneyUtils.formatPoisha(net, currency, strings.language)}"
        canvas.drawText(incStr, margin, y, headerPaint.apply { color = Color.parseColor("#16A34A") })
        canvas.drawText(expStr, margin + 175f, y, headerPaint.apply { color = Color.parseColor("#EF4444") })
        canvas.drawText(netStr, margin + 350f, y, headerPaint.apply { color = Color.parseColor("#0F172A") })
        y += 20f

        drawTableHeader()

        for (tx in transactions) {
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 44f
                drawTableHeader()
            }
            val dateStr = DateUtils.formatDate(tx.timestamp, strings).take(14)
            val catStr = strings.categoryName(tx.categoryId).take(16)
            val walletStr = (walletMap[tx.walletId]?.name ?: "").take(12)
            val descStr = tx.description.take(24)
            val amtPaint = if (tx.type == "INCOME" || tx.type == "REFUND") incomePaint else expensePaint
            val amtStr = MoneyUtils.formatPoisha(
                if (tx.type == "EXPENSE" || tx.type == "TRANSFER_OUT") -tx.amountPoisha else tx.amountPoisha,
                currency,
                strings.language,
                showSign = true
            )
            canvas.drawText(dateStr, margin, y, bodyPaint)
            canvas.drawText(catStr, margin + 100f, y, bodyPaint)
            canvas.drawText(walletStr, margin + 215f, y, bodyPaint)
            canvas.drawText(descStr, margin + 300f, y, bodyPaint)
            canvas.drawText(amtStr, pageWidth - margin - 75f, y, amtPaint)
            y += 16f
        }

        doc.finishPage(page)
        val file = File(exportsDir(context), "${sanitizeFileName(title)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /**
     * Generates a standards-compliant OOXML Excel (.xlsx) workbook using pure JDK ZipOutputStream.
     * Opens natively in Microsoft Excel, Google Sheets, and LibreOffice without heavy POI deps.
     */
    fun buildXlsxBytes(
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        currency: AppCurrency,
        strings: HisabStrings
    ): ByteArray {
        val walletMap = wallets.associateBy { it.id }
        val rows = mutableListOf<List<String>>()
        rows.add(listOf("Date", "Type", "Category", "Wallet", "Payment Method", "Amount (${currency.code})", "Description", "Note", "ID"))
        for (tx in transactions) {
            rows.add(
                listOf(
                    DateUtils.formatDateTime(tx.timestamp, strings),
                    tx.type,
                    strings.categoryName(tx.categoryId),
                    walletMap[tx.walletId]?.name ?: tx.walletId,
                    strings.paymentMethodName(tx.paymentMethod),
                    MoneyUtils.formatPlainAmount(tx.amountPoisha),
                    tx.description,
                    tx.note,
                    tx.id
                )
            )
        }

        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, cols ->
                val rowNum = rIdx + 1
                append("""<row r="$rowNum">""")
                cols.forEachIndexed { cIdx, value ->
                    val cellRef = "${('A' + cIdx)}$rowNum"
                    val isNumeric = rIdx > 0 && cIdx == 5
                    if (isNumeric) {
                        append("""<c r="$cellRef"><v>${xmlEscape(value)}</v></c>""")
                    } else {
                        append("""<c r="$cellRef" t="inlineStr"><is><t>${xmlEscape(value)}</t></is></c>""")
                    }
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="HisabPro" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rels)
            addEntry("xl/workbook.xml", workbook)
            addEntry("xl/_rels/workbook.xml.rels", workbookRels)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return baos.toByteArray()
    }

    fun exportExcel(
        context: Context,
        title: String,
        transactions: List<TransactionEntity>,
        wallets: List<WalletEntity>,
        currency: AppCurrency,
        strings: HisabStrings
    ): File {
        val file = File(exportsDir(context), "${sanitizeFileName(title)}.xlsx")
        file.writeBytes(buildXlsxBytes(transactions, wallets, currency, strings))
        return file
    }

    fun exportJsonBackup(context: Context, jsonContent: String, userId: String): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "hisabpro_backup_${sanitizeFileName(userId.take(8))}_${System.currentTimeMillis()}.json")
        file.writeText(jsonContent, Charsets.UTF_8)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
            "\"$escaped\""
        } else escaped
    }

    private fun xmlEscape(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(48).ifBlank { "hisabpro_report" }
}
