package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AppDatabase
import com.example.data.NotificationSettings
import com.example.data.PreferencesManager
import com.example.data.ProfileBundle
import com.example.data.ScheduleRepository
import com.example.model.ScheduleTask
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

object NotificationScheduler {
    private const val PREF_ALARM_TRACKER = "tgb_alarm_tracker"
    private const val KEY_TASK_REQUEST_CODES = "task_request_codes"
    private const val STREAK_REQUEST_CODE = 999
    private const val MAX_SCHEDULED_TASKS = 48
    private const val LOOKAHEAD_MS = 14L * 24L * 60L * 60L * 1000L

    private data class ScheduledAlarmItem(
        val task: ScheduleTask,
        val triggerAtMillis: Long
    )

    suspend fun rescheduleAll(context: Context): Int = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        NotificationHelper.ensureChannels(appContext)
        val prefs = PreferencesManager(appContext)
        val settings = prefs.getNotificationSettingsOnce()
        val activeEmail = prefs.getActiveEmailOnce()
        val db = AppDatabase.getInstance(appContext)
        val repo = ScheduleRepository(appContext, db.scheduleDao(), prefs)
        val bundle = repo.getBundleOnce(activeEmail)

        rescheduleForBundle(appContext, bundle, settings)
    }

    fun rescheduleForBundle(
        context: Context,
        bundle: ProfileBundle?,
        settings: NotificationSettings
    ): Int {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return 0

        cancelTrackedTaskAlarms(appContext, alarmManager)
        cancelStreakAlarm(appContext, alarmManager)

        if (!settings.notificationsEnabled || bundle == null) {
            return 0
        }

        val now = System.currentTimeMillis()
        val upcoming = computeUpcomingTasks(bundle, settings.taskLeadMinutes, now)
        val scheduledCodes = HashSet<String>(upcoming.size)

        upcoming.forEach { item ->
            val reqCode = taskRequestCode(item.task.id)
            val intent = Intent(appContext, TaskReminderReceiver::class.java).apply {
                putExtra(NotificationHelper.EXTRA_EMAIL, bundle.email)
                putExtra(NotificationHelper.EXTRA_TASK_ID, item.task.id)
                putExtra(NotificationHelper.EXTRA_LEAD_MINUTES, settings.taskLeadMinutes)
            }
            val pending = PendingIntent.getBroadcast(
                appContext,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleWakeupAlarm(alarmManager, item.triggerAtMillis, pending)
            scheduledCodes.add(reqCode.toString())
        }

        appContext.getSharedPreferences(PREF_ALARM_TRACKER, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_TASK_REQUEST_CODES, scheduledCodes)
            .apply()

        if (settings.streakReminderEnabled) {
            val nextStreakMs = computeNextDailyMillis(
                hour = settings.streakReminderHour,
                minute = settings.streakReminderMinute,
                nowMillis = now
            )
            val streakIntent = Intent(appContext, StreakReminderReceiver::class.java)
            val streakPending = PendingIntent.getBroadcast(
                appContext,
                STREAK_REQUEST_CODE,
                streakIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleWakeupAlarm(alarmManager, nextStreakMs, streakPending)
        }

        return upcoming.size
    }

    fun countUpcomingTasks(bundle: ProfileBundle?, leadMinutes: Int): Int {
        if (bundle == null) return 0
        return computeUpcomingTasks(bundle, leadMinutes, System.currentTimeMillis()).size
    }

    private fun computeUpcomingTasks(
        bundle: ProfileBundle,
        leadMinutes: Int,
        nowMillis: Long
    ): List<ScheduledAlarmItem> {
        val cal = Calendar.getInstance()
        val maxMillis = nowMillis + LOOKAHEAD_MS
        val items = ArrayList<ScheduledAlarmItem>()

        bundle.tasks.forEach { task ->
            if (task.done) return@forEach
            val hm = parseTimeHHMM(task.start) ?: return@forEach
            val dayDate = DateUtils.getDateForWeekDay(bundle.baseMondayIso, task.week, task.day)
            cal.time = dayDate
            cal.set(Calendar.HOUR_OF_DAY, hm.first)
            cal.set(Calendar.MINUTE, hm.second)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MINUTE, -leadMinutes.coerceIn(0, 60))

            val triggerMs = cal.timeInMillis
            if (triggerMs in (nowMillis + 2_000L)..maxMillis) {
                items.add(ScheduledAlarmItem(task = task, triggerAtMillis = triggerMs))
            }
        }

        items.sortBy { it.triggerAtMillis }
        return if (items.size > MAX_SCHEDULED_TASKS) items.subList(0, MAX_SCHEDULED_TASKS) else items
    }

    private fun parseTimeHHMM(raw: String): Pair<Int, Int>? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    private fun computeNextDailyMillis(hour: Int, minute: Int, nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleWakeupAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelTrackedTaskAlarms(context: Context, alarmManager: AlarmManager) {
        val sp = context.getSharedPreferences(PREF_ALARM_TRACKER, Context.MODE_PRIVATE)
        val stored = sp.getStringSet(KEY_TASK_REQUEST_CODES, emptySet()).orEmpty()
        stored.forEach { rawCode ->
            val code = rawCode.toIntOrNull() ?: return@forEach
            val intent = Intent(context, TaskReminderReceiver::class.java)
            val existing = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
        sp.edit().remove(KEY_TASK_REQUEST_CODES).apply()
    }

    private fun cancelStreakAlarm(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, StreakReminderReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            STREAK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun taskRequestCode(taskId: String): Int =
        1000 + (taskId.hashCode() and 0x0FFFFFFF)
}
