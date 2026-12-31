package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object DateUtils {
    val DAY_LABELS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val DAY_FULL_NAMES = listOf("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ Nhật")

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortDateFormat = SimpleDateFormat("dd/MM", Locale.US)
    private val headerClockFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val fullDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    private val icsFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)

    private data class CachedWeekDay(val millis: Long, val iso: String)

    private val parsedBaseCache = ConcurrentHashMap<String, Long>()
    private val weekDayCache = ConcurrentHashMap<String, CachedWeekDay>()

    @Volatile
    private var cachedTodayMinuteKey: Long = -1L

    @Volatile
    private var cachedTodayIso: String = ""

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
        parsedBaseCache[iso]?.let { return Date(it) }
        val parsed = try {
            synchronized(isoFormat) { isoFormat.parse(iso) } ?: getMondayOfDate()
        } catch (_: Exception) {
            getMondayOfDate()
        }
        if (parsedBaseCache.size > 64) parsedBaseCache.clear()
        parsedBaseCache[iso] = parsed.time
        return parsed
    }

    private fun getCachedWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): CachedWeekDay {
        val key = "$baseMondayIso:$weekNum:$dayIdx"
        weekDayCache[key]?.let { return it }
        val base = parseISODate(baseMondayIso)
        val cal = Calendar.getInstance()
        cal.time = base
        cal.add(Calendar.DAY_OF_MONTH, (weekNum - 1) * 7 + dayIdx)
        val dt = cal.time
        val entry = CachedWeekDay(dt.time, toISODate(dt))
        if (weekDayCache.size > 512) weekDayCache.clear()
        weekDayCache[key] = entry
        return entry
    }

    fun getDateForWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Date {
        return Date(getCachedWeekDay(baseMondayIso, weekNum, dayIdx).millis)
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

    fun todayISO(): String {
        val minuteBucket = System.currentTimeMillis() / 15_000L
        if (minuteBucket == cachedTodayMinuteKey && cachedTodayIso.isNotEmpty()) {
            return cachedTodayIso
        }
        val iso = toISODate(Date())
        cachedTodayIso = iso
        cachedTodayMinuteKey = minuteBucket
        return iso
    }

    fun isTodayWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        return getCachedWeekDay(baseMondayIso, weekNum, dayIdx).iso == todayISO()
    }

    fun isPastWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        return getCachedWeekDay(baseMondayIso, weekNum, dayIdx).iso < todayISO()
    }

    fun isFutureWeekDay(baseMondayIso: String, weekNum: Int, dayIdx: Int): Boolean {
        return getCachedWeekDay(baseMondayIso, weekNum, dayIdx).iso > todayISO()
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

    /**
     * 1-based week offset between baseMondayIso and today's Monday (may exceed totalWeeks if a new week began).
     */
    fun rawRealWeekIndex(baseMondayIso: String, now: Date = Date()): Int {
        val baseMon = getMondayOfDate(parseISODate(baseMondayIso))
        val todayMon = getMondayOfDate(now)
        val diffDays = Math.round((todayMon.time - baseMon.time).toDouble() / 86_400_000.0).toInt()
        return (diffDays / 7) + 1
    }

    /**
     * Clamped 1-based current week index within [1, totalWeeks].
     */
    fun currentRealWeek(baseMondayIso: String, totalWeeks: Int, now: Date = Date()): Int {
        return rawRealWeekIndex(baseMondayIso, now).coerceIn(1, totalWeeks.coerceAtLeast(1))
    }
}
