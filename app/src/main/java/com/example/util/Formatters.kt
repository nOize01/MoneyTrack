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

    fun formatMonthDateRange(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDay = shortDateFormat.format(cal.time)
        val lastDayNum = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, lastDayNum)
        val lastDay = shortDateFormat.format(cal.time)
        return "$firstDay – $lastDay"
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun remainingDaysInMonth(year: Int, monthZeroBased: Int): Int {
        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val totalDays = daysInMonth(year, monthZeroBased)
        return when {
            year == nowYear && monthZeroBased == nowMonth -> {
                (totalDays - now.get(Calendar.DAY_OF_MONTH) + 1).coerceAtLeast(1)
            }
            year > nowYear || (year == nowYear && monthZeroBased > nowMonth) -> totalDays
            else -> 1
        }
    }

    fun elapsedDaysInMonth(year: Int, monthZeroBased: Int): Int {
        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH)
        val totalDays = daysInMonth(year, monthZeroBased)
        return when {
            year == nowYear && monthZeroBased == nowMonth -> {
                now.get(Calendar.DAY_OF_MONTH).coerceIn(1, totalDays)
            }
            year < nowYear || (year == nowYear && monthZeroBased < nowMonth) -> totalDays
            else -> 1
        }
    }

    /**
     * Converts Material 3 DateRangePicker UTC midnight epoch millis to local timezone
     * start-of-day (00:00:00.000) or end-of-day (23:59:59.999) without shifting calendar day.
     */
    fun utcPickerMillisToLocalDayStart(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun utcPickerMillisToLocalDayEnd(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun isInDateRange(timestamp: Long, startLocalMillis: Long, endLocalMillis: Long): Boolean {
        return timestamp in startLocalMillis..endLocalMillis
    }

    fun formatDateRangeSubtitle(startLocalMillis: Long, endLocalMillis: Long): String {
        return if (isSameDay(startLocalMillis, endLocalMillis)) {
            fullDateFormat.format(Date(startLocalMillis))
        } else {
            "${shortDateFormat.format(Date(startLocalMillis))} – ${fullDateFormat.format(Date(endLocalMillis))}"
        }
    }

    fun inclusiveDaysBetween(startLocalMillis: Long, endLocalMillis: Long): Int {
        val diff = (endLocalMillis - startLocalMillis).coerceAtLeast(0L)
        return ((diff / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    }
}
