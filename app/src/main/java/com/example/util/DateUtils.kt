package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    val DAY_LABELS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val DAY_FULL_NAMES = listOf("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật")

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortDateFormat = SimpleDateFormat("dd/MM", Locale.US)
    private val headerClockFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val fullDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    private val icsFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)

    fun getMondayOfDate(date: Date = Date()): Date {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val diff = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_MONTH, diff)
        return cal.time
    }

    fun toISODate(date: Date): String = synchronized(isoFormat) { isoFormat.format(date) }

    fun parseISODate(iso: String): Date {
        return try {
            synchronized(isoFormat) { isoFormat.parse(iso) } ?: getMondayOfDate()
        } catch (_: Exception) {
            getMondayOfDate()
        }
    }

    fun getDateForWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Date {
        val base = parseISODate(baseMondayIso)
        val cal = Calendar.getInstance()
        cal.time = base
        cal.add(Calendar.DAY_OF_MONTH, (weekNum - 1) * 7 + dayIdx)
        return cal.time
    }

    fun formatShortDate(date: Date): String = synchronized(shortDateFormat) { shortDateFormat.format(date) }

    fun formatIcsDateTime(date: Date, hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        return synchronized(icsFormat) { icsFormat.format(cal.time) }
    }

    fun todayDayIndex(): Int {
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 6 else dow - 2
    }

    fun todayISO(): String = toISODate(Date())

    fun isTodayWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        val targetIso = toISODate(getDateForWeekDay(baseMondayIso, weekNum, dayIdx))
        return targetIso == todayISO()
    }

    fun isPastWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        val targetIso = toISODate(getDateForWeekDay(baseMondayIso, weekNum, dayIdx))
        return targetIso < todayISO()
    }

    fun isFutureWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        val targetIso = toISODate(getDateForWeekDay(baseMondayIso, weekNum, dayIdx))
        return targetIso > todayISO()
    }

    fun formatHeaderDateTime(now: Date = Date()): String {
        val cal = Calendar.getInstance()
        cal.time = now
        val vnDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Chủ Nhật"
            Calendar.MONDAY -> "Thứ Hai"
            Calendar.TUESDAY -> "Thứ Ba"
            Calendar.WEDNESDAY -> "Thứ Tư"
            Calendar.THURSDAY -> "Thứ Năm"
            Calendar.FRIDAY -> "Thứ Sáu"
            else -> "Thứ Bảy"
        }
        val time = synchronized(headerClockFormat) { headerClockFormat.format(now) }
        val dateStr = synchronized(fullDateFormat) { fullDateFormat.format(now) }
        return "$time • $vnDay, $dateStr"
    }

    fun currentTimeHHMM(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun getYearMonth(date: Date): String {
        val cal = Calendar.getInstance()
        cal.time = date
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun getHalfYearKey(date: Date): String {
        val cal = Calendar.getInstance()
        cal.time = date
        val half = if (cal.get(Calendar.MONTH) < 6) "H1" else "H2"
        return String.format(Locale.US, "%04d-%s", cal.get(Calendar.YEAR), half)
    }

    fun getPreviousMonthKey(now: Date = Date()): String {
        val cal = Calendar.getInstance()
        cal.time = now
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, -1)
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }
}
