package com.example.core.util

import com.example.core.i18n.AppLanguage
import java.util.Locale
import kotlin.math.abs

enum class AppCurrency(val code: String, val symbol: String, val label: String) {
    BDT("BDT", "৳", "BDT (৳)"),
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    INR("INR", "₹", "INR (₹)"),
    GBP("GBP", "£", "GBP (£)");

    companion object {
        fun fromCode(code: String): AppCurrency =
            entries.firstOrNull { it.code == code } ?: BDT
    }
}

object MoneyUtils {
    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    /**
     * Parses a user-entered decimal currency string (supporting both Latin and Bengali digits)
     * strictly into exact integer Poisha (100 Poisha = 1 unit). Returns null if invalid.
     */
    fun parseToPoisha(raw: String): Long? {
        val normalized = normalizeDigits(raw.trim())
            .replace(",", "")
            .replace("৳", "")
            .replace("$", "")
            .replace("€", "")
            .replace("₹", "")
            .replace("£", "")
            .trim()
        if (normalized.isEmpty()) return null
        val match = Regex("^(\\d+)(?:\\.(\\d{1,2}))?$").matchEntire(normalized) ?: return null
        val major = match.groupValues[1].toLongOrNull() ?: return null
        val minorStr = match.groupValues[2].padEnd(2, '0')
        val minor = if (minorStr.isEmpty()) 0L else minorStr.toLongOrNull() ?: return null
        return major * 100L + minor
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            sb.append(if (idx >= 0) ('0' + idx) else ch)
        }
        return sb.toString()
    }

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(if (ch in '0'..'9') BENGALI_DIGITS[ch - '0'] else ch)
        }
        return sb.toString()
    }

    fun localizeDigits(input: String, language: AppLanguage): String =
        if (language == AppLanguage.BENGALI) toBengaliDigits(input) else input

    fun formatPoisha(
        poisha: Long,
        currency: AppCurrency = AppCurrency.BDT,
        language: AppLanguage = AppLanguage.BENGALI,
        showSign: Boolean = false,
        compactDecimals: Boolean = true
    ): String {
        val negative = poisha < 0L
        val absVal = abs(poisha)
        val major = absVal / 100L
        val minor = absVal % 100L
        val majorFormatted = formatWithGrouping(major, currency == AppCurrency.BDT || currency == AppCurrency.INR)
        val numberStr = if (compactDecimals && minor == 0L) {
            majorFormatted
        } else {
            String.format(Locale.US, "%s.%02d", majorFormatted, minor)
        }
        val sign = when {
            negative -> "-"
            showSign && poisha > 0L -> "+"
            else -> ""
        }
        val raw = "$sign${currency.symbol}$numberStr"
        return localizeDigits(raw, language)
    }

    fun formatPlainAmount(poisha: Long): String {
        val absVal = abs(poisha)
        val major = absVal / 100L
        val minor = absVal % 100L
        return if (minor == 0L) "$major" else String.format(Locale.US, "%d.%02d", major, minor)
    }

    private fun formatWithGrouping(value: Long, southAsianGrouping: Boolean): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        var rest = s.dropLast(3)
        val groups = mutableListOf<String>()
        val groupSize = if (southAsianGrouping) 2 else 3
        while (rest.length > groupSize) {
            groups.add(rest.takeLast(groupSize))
            rest = rest.dropLast(groupSize)
        }
        if (rest.isNotEmpty()) groups.add(rest)
        return groups.reversed().joinToString(",") + "," + lastThree
    }

    fun formatPercent(fraction: Float, language: AppLanguage): String {
        val pct = (fraction * 100f).toInt().coerceAtLeast(0)
        return localizeDigits("$pct%", language)
    }
}
