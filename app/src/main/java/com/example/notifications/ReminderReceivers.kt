package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.data.PreferencesManager
import com.example.data.ScheduleRepository
import com.example.util.DateUtils
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action
        val extraEmail = intent.getStringExtra(NotificationHelper.EXTRA_EMAIL)
        val extraTaskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID)
        val leadMinutes = intent.getIntExtra(NotificationHelper.EXTRA_LEAD_MINUTES, 10)
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(appContext)
                val settings = prefs.getNotificationSettingsOnce()
                val db = AppDatabase.getInstance(appContext)
                val repo = ScheduleRepository(appContext, db.scheduleDao(), prefs)
                val email = extraEmail ?: prefs.getActiveEmailOnce()
                val bundle = repo.getBundleOnce(email) ?: return@launch
                val task = extraTaskId?.let { tid -> bundle.tasks.firstOrNull { it.id == tid } }

                if (action == NotificationHelper.ACTION_MARK_TASK_DONE) {
                    if (task != null && !task.done && DateUtils.isTodayWeekDay(bundle.baseMondayIso, task.week, task.day)) {
                        repo.upsertTask(bundle.email, task.copy(done = true, madeUp = false))
                    }
                    if (notifId != -1) {
                        NotificationHelper.cancelNotification(appContext, notifId)
                    }
                    NotificationScheduler.rescheduleAll(appContext)
                    WidgetUpdater.updateAllBlocking(appContext)
                    return@launch
                }

                if (settings.notificationsEnabled && task != null && !task.done) {
                    val isToday = DateUtils.isTodayWeekDay(bundle.baseMondayIso, task.week, task.day)
                    NotificationHelper.showTaskNotification(
                        context = appContext,
                        email = bundle.email,
                        task = task,
                        leadMinutes = leadMinutes,
                        canQuickCompleteToday = isToday
                    )
                }
                NotificationScheduler.rescheduleAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class StreakReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(appContext)
                val settings = prefs.getNotificationSettingsOnce()
                if (!settings.notificationsEnabled || !settings.streakReminderEnabled) {
                    NotificationScheduler.rescheduleAll(appContext)
                    return@launch
                }

                val email = prefs.getActiveEmailOnce()
                val db = AppDatabase.getInstance(appContext)
                val repo = ScheduleRepository(appContext, db.scheduleDao(), prefs)
                val bundle = repo.getBundleOnce(email)

                if (bundle != null) {
                    val todayIso = DateUtils.todayISO()
                    val todayTasks = bundle.tasks.filter {
                        DateUtils.getDateForWeekDay(bundle.baseMondayIso, it.week, it.day).let { dt ->
                            DateUtils.toISODate(dt) == todayIso
                        }
                    }
                    val totalToday = todayTasks.size
                    val doneToday = todayTasks.count { it.done }
                    if (totalToday > 0 && doneToday < totalToday) {
                        val pctToday = ((doneToday * 100f) / totalToday).roundToInt()
                        val needed = (ceil(totalToday * 0.8).toInt() - doneToday).coerceAtLeast(1)

                        var streak = 0
                        val grouped = bundle.tasks.groupBy { (it.week.toLong() shl 4) or it.day.toLong() }
                        for (w in 1..bundle.totalWeeks) {
                            for (d in 0..6) {
                                val list = grouped[(w.toLong() shl 4) or d.toLong()].orEmpty()
                                if (list.isNotEmpty()) {
                                    val dayPct = ((list.count { it.done } * 100f) / list.size).roundToInt()
                                    if (dayPct >= 80) streak++
                                }
                            }
                        }

                        NotificationHelper.showStreakNotification(
                            context = appContext,
                            streakDays = streak,
                            doneToday = doneToday,
                            totalToday = totalToday,
                            percentToday = pctToday,
                            neededFor80 = needed
                        )
                    }
                }

                // Always reschedule tomorrow's streak reminder
                NotificationScheduler.rescheduleAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        if (!supported) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                NotificationScheduler.rescheduleAll(appContext)
                WidgetUpdater.updateAllBlocking(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
