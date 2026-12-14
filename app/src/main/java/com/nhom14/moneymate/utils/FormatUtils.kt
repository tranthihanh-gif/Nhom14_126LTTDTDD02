package com.nhom14.moneymate.utils

import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FormatUtils {

    private val vnLocale = Locale("vi", "VN")
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", vnLocale)
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", vnLocale)
    private val dayMonthFormat = SimpleDateFormat("dd/MM", vnLocale)
    private val fullDateHeaderFormat = SimpleDateFormat("EEEE, dd 'Tháng' M, yyyy", vnLocale)

    fun formatMoney(amount: Double, currencyCode: String = "VND", showPlusSign: Boolean = false): String {
        val symbols = DecimalFormatSymbols(vnLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val absVal = kotlin.math.abs(amount)
        val formattedNumber = when (currencyCode) {
            "USD", "EUR" -> {
                val df = DecimalFormat("#,##0.##", symbols)
                df.format(absVal)
            }
            else -> {
                val df = DecimalFormat("#,##0", symbols)
                df.format(kotlin.math.round(absVal).toLong())
            }
        }
        val sign = when {
            amount < 0 -> "-"
            showPlusSign && amount > 0 -> "+"
            else -> ""
        }
        return when (currencyCode) {
            "USD" -> "$sign\$$formattedNumber"
            "EUR" -> "$sign€$formattedNumber"
            else -> "$sign$formattedNumber đ"
        }
    }

    fun formatMoneyNumberOnly(amount: Double): String {
        val symbols = DecimalFormatSymbols(vnLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val df = DecimalFormat("#,##0", symbols)
        return df.format(kotlin.math.round(amount).toLong())
    }

    fun parseAmount(raw: String): Double {
        val cleaned = raw
            .replace("đ", "", ignoreCase = true)
            .replace("VND", "", ignoreCase = true)
            .replace("$", "")
            .replace("€", "")
            .replace(".", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    fun formatPercent(percent: Double): String {
        val clamped = if (percent.isNaN() || percent.isInfinite()) 0.0 else percent
        return if (clamped % 1.0 == 0.0) {
            "${clamped.toInt()}%"
        } else {
            String.format(vnLocale, "%.1f%%", clamped)
        }
    }

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatDayMonth(millis: Long): String = dayMonthFormat.format(Date(millis))

    fun formatTodayHeader(millis: Long = System.currentTimeMillis()): String {
        val str = fullDateHeaderFormat.format(Date(millis))
        return str.replaceFirstChar { if (it.isLowerCase()) it.titlecase(vnLocale) else it.toString() }
    }

    fun formatMonthYear(month: Int, year: Int): String = "Tháng $month, $year"

    fun currentMonthYear(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return Pair(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
    }

    fun monthRangeMillis(month: Int, year: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return Pair(start, end)
    }

    fun dayRangeMillis(anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 24L * 60 * 60 * 1000 - 1
        return Pair(start, end)
    }

    fun weekRangeMillis(anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = start + 7L * 24 * 60 * 60 * 1000 - 1
        return Pair(start, end)
    }

    fun yearRangeMillis(year: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return Pair(start, end)
    }

    fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
