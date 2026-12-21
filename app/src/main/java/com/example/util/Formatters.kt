package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    private val numberFormat = NumberFormat.getNumberInstance(indonesiaLocale)

    private val shortDateFormat = SimpleDateFormat("dd MMM", indonesiaLocale)
    private val fullDateFormat = SimpleDateFormat("dd MMM yyyy", indonesiaLocale)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesiaLocale)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", indonesiaLocale)

    fun formatRupiah(amount: Long, showSign: Boolean = false, isIncome: Boolean = true): String {
        val formatted = numberFormat.format(abs(amount))
        val prefix = when {
            amount < 0 -> "-Rp "
            showSign && isIncome -> "+Rp "
            showSign && !isIncome -> "-Rp "
            else -> "Rp "
        }
        return "$prefix$formatted"
    }

    fun formatCompactRupiah(amount: Long): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000L -> String.format(indonesiaLocale, "%sRp %.1fM", sign, absVal / 1_000_000_000.0)
            absVal >= 1_000_000L -> String.format(indonesiaLocale, "%sRp %.1f jt", sign, absVal / 1_000_000.0)
            absVal >= 1_000L -> String.format(indonesiaLocale, "%sRp %d rb", sign, absVal / 1_000L)
            else -> "${sign}Rp $absVal"
        }
    }

    fun formatShortDate(timestamp: Long): String = shortDateFormat.format(Date(timestamp))

    fun formatFullDate(timestamp: Long): String = fullDateFormat.format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String = dateTimeFormat.format(Date(timestamp))

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun isSameDay(ts1: Long, ts2: Long): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = ts1 }
        val c2 = Calendar.getInstance().apply { timeInMillis = ts2 }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    fun isInMonth(timestamp: Long, year: Int, monthZeroBased: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
    }
}
