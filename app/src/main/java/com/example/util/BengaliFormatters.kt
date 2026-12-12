package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object BengaliFormatters {
    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bengaliDays = arrayOf(
        "রবিবার",
        "সোমবার",
        "মঙ্গলবার",
        "বুধবার",
        "বৃহস্পতিবার",
        "শুক্রবার",
        "শনিবার"
    )

    private val bengaliMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatter = DecimalFormat("#,##0", symbols)
        return toBengaliDigits(formatter.format(value))
    }

    fun formatTaka(value: Long): String = "${formatInt(value)} ৳"

    fun formatHours(hours: Double): String {
        val text = if (hours % 1.0 == 0.0) {
            hours.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", hours).trimEnd('0').trimEnd('.')
        }
        return toBengaliDigits(text)
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun currentMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun monthKeyFromDate(dateIso: String): String {
        return if (dateIso.length >= 7) dateIso.substring(0, 7) else currentMonthKey()
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parts = monthKey.split("-")
        if (parts.size == 2) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            if (year != null && month != null) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
                cal.set(Calendar.DAY_OF_MONTH, 1)
            }
        }
        cal.add(Calendar.MONTH, deltaMonths)
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(cal.time)
    }

    fun getBengaliMonthTitle(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return toBengaliDigits(monthKey)
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val monthName = bengaliMonths.getOrElse(monthIdx) { monthKey }
        return "$monthName ${toBengaliDigits(year)}"
    }

    fun getBengaliWeekday(dateIso: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateIso) ?: return ""
            val cal = Calendar.getInstance().apply { time = date }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sunday .. 7 = Saturday
            bengaliDays.getOrElse(dayOfWeek - 1) { "" }
        } catch (_: Exception) {
            ""
        }
    }

    fun formatDisplayDate(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return toBengaliDigits(dateIso)
        val year = toBengaliDigits(parts[0])
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val day = toBengaliDigits(parts[2].toIntOrNull()?.toString() ?: parts[2])
        val monthName = bengaliMonths.getOrElse(monthIdx) { parts[1] }
        return "$day $monthName $year"
    }

    fun formatShortDisplayDate(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return toBengaliDigits(dateIso)
        return "${toBengaliDigits(parts[2])}/${toBengaliDigits(parts[1])}/${toBengaliDigits(parts[0])}"
    }

    fun parseUtcMillisToIsoDate(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(cal.time)
    }

    fun isoDateToUtcMillis(dateIso: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            sdf.parse(dateIso)?.time
        } catch (_: Exception) {
            null
        }
    }

    data class MonthDayInfo(
        val dayNumber: Int,
        val dayPadded: String,
        val dateIso: String,
        val dayName: String,
        val dayOfWeek: Int, // Calendar.SUNDAY=1 .. Calendar.SATURDAY=7
    )

    fun getDaysInMonth(monthKey: String): List<MonthDayInfo> {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 2) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            if (y != null && m != null) {
                cal.set(Calendar.YEAR, y)
                cal.set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
            }
        }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        return (1..maxDay).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val dateIso = sdf.format(cal.time)
            MonthDayInfo(
                dayNumber = day,
                dayPadded = toBengaliDigits(day.toString().padStart(2, '0')),
                dateIso = dateIso,
                dayName = bengaliDays.getOrElse(dow - 1) { "" },
                dayOfWeek = dow,
            )
        }
    }

    fun getMonthNames(): List<Pair<Int, String>> =
        bengaliMonths.mapIndexed { index, name -> (index + 1) to name }

    fun getOffDayOptions(): List<Pair<Int, String>> = listOf(
        Calendar.FRIDAY to "শুক্রবার (Friday)",
        Calendar.SATURDAY to "শনিবার (Saturday)",
        Calendar.SUNDAY to "রবিবার (Sunday)",
        Calendar.MONDAY to "সোমবার (Monday)",
        Calendar.TUESDAY to "মঙ্গলবার (Tuesday)",
        Calendar.WEDNESDAY to "বুধবার (Wednesday)",
        Calendar.THURSDAY to "বৃহস্পতিবার (Thursday)",
        0 to "কোনো সাপ্তাহিক ছুটি নেই",
    )
}
