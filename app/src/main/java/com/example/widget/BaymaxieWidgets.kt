package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.PreferencesManager
import com.example.data.ScheduleRepository
import com.example.model.ScheduleTask
import com.example.notifications.NotificationScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

object WidgetUpdater {
    const val ACTION_TOGGLE_TASK = "com.example.widget.ACTION_TOGGLE_TASK"
    const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH"
    const val EXTRA_EMAIL = "extra_email"
    const val EXTRA_TASK_ID = "extra_task_id"

    private val ROW_IDS = intArrayOf(R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
    private val CHECK_BOX_IDS = intArrayOf(R.id.widget_check_box_0, R.id.widget_check_box_1, R.id.widget_check_box_2, R.id.widget_check_box_3)
    private val CHECK_ICON_IDS = intArrayOf(R.id.widget_check_icon_0, R.id.widget_check_icon_1, R.id.widget_check_icon_2, R.id.widget_check_icon_3)
    private val ROW_TEXT_IDS = intArrayOf(R.id.widget_row_text_0, R.id.widget_row_text_1, R.id.widget_row_text_2, R.id.widget_row_text_3)
    private val TITLE_IDS = intArrayOf(R.id.widget_title_0, R.id.widget_title_1, R.id.widget_title_2, R.id.widget_title_3)
    private val META_IDS = intArrayOf(R.id.widget_meta_0, R.id.widget_meta_1, R.id.widget_meta_2, R.id.widget_meta_3)

    private data class TodayWidgetSnapshot(
        val email: String,
        val currentWeek: Int,
        val dayTitle: String,
        val streakDays: Int,
        val doneToday: Int,
        val totalToday: Int,
        val percentToday: Int,
        val sortedTasks: List<ScheduleTask>,
        val nextTaskText: String
    )

    fun triggerAsyncUpdate(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val compactIds = manager.getAppWidgetIds(ComponentName(appContext, CompactProgressWidgetProvider::class.java))
        val mediumIds = manager.getAppWidgetIds(ComponentName(appContext, MediumTasksWidgetProvider::class.java))
        if (compactIds.isEmpty() && mediumIds.isEmpty()) return

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            updateAllBlocking(appContext)
        }
    }

    suspend fun updateAllBlocking(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val compactIds = manager.getAppWidgetIds(ComponentName(appContext, CompactProgressWidgetProvider::class.java))
        val mediumIds = manager.getAppWidgetIds(ComponentName(appContext, MediumTasksWidgetProvider::class.java))
        if (compactIds.isEmpty() && mediumIds.isEmpty()) return

        val snapshot = loadSnapshot(appContext)
        if (compactIds.isNotEmpty()) {
            val rv = buildCompactViews(appContext, snapshot)
            compactIds.forEach { manager.updateAppWidget(it, rv) }
        }
        if (mediumIds.isNotEmpty()) {
            val rv = buildMediumViews(appContext, snapshot)
            mediumIds.forEach { manager.updateAppWidget(it, rv) }
        }
    }

    private suspend fun loadSnapshot(context: Context): TodayWidgetSnapshot {
        val prefs = PreferencesManager(context)
        val db = AppDatabase.getInstance(context)
        val repo = ScheduleRepository(context, db.scheduleDao(), prefs)
        val email = prefs.getActiveEmailOnce()
        val bundle = repo.getBundleOnce(email)

        val todayIdx = DateUtils.todayDayIndex()
        val shortDate = DateUtils.formatShortDate(Date())
        val dayTitle = "${DateUtils.DAY_FULL_NAMES[todayIdx]} ($shortDate)"

        if (bundle == null) {
            return TodayWidgetSnapshot(
                email = email,
                currentWeek = 1,
                dayTitle = dayTitle,
                streakDays = 0,
                doneToday = 0,
                totalToday = 0,
                percentToday = 0,
                sortedTasks = emptyList(),
                nextTaskText = "🌸 Chạm để mở lịch trình nha~"
            )
        }

        val currentWeek = DateUtils.currentRealWeek(bundle.baseMondayIso, bundle.totalWeeks)
        val todayIso = DateUtils.todayISO()
        val todayTasks = bundle.tasks.filter {
            DateUtils.toISODate(DateUtils.getDateForWeekDay(bundle.baseMondayIso, it.week, it.day)) == todayIso
        }
        // Prioritize undone tasks first so the user always sees what remains today
        val sortedTasks = todayTasks.sortedWith(
            compareBy<ScheduleTask> { if (it.done) 1 else 0 }
                .thenBy { it.start }
                .thenBy { it.sortOrder }
        )

        val total = todayTasks.size
        val done = todayTasks.count { it.done }
        val pct = if (total > 0) ((done * 100f) / total).roundToInt() else 0

        // Compute streak days (>=80% per day with tasks)
        val dayTotals = HashMap<Long, Int>()
        val dayDones = HashMap<Long, Int>()
        bundle.tasks.forEach { t ->
            val key = (t.week.toLong() shl 4) or t.day.toLong()
            dayTotals[key] = (dayTotals[key] ?: 0) + 1
            if (t.done) dayDones[key] = (dayDones[key] ?: 0) + 1
        }
        var streak = 0
        dayTotals.forEach { (key, tot) ->
            if (tot > 0) {
                val d = dayDones[key] ?: 0
                if (((d * 100f) / tot).roundToInt() >= 80) streak++
            }
        }

        val nextUndone = sortedTasks.firstOrNull { !it.done }
        val nextText = when {
            total == 0 -> "Ara ara~ Hôm nay trống lịch!"
            nextUndone != null -> "⏰ ${nextUndone.start} • ${nextUndone.title}"
            else -> "💗 Mission complete! 100% hôm nay!"
        }

        return TodayWidgetSnapshot(
            email = bundle.email,
            currentWeek = currentWeek,
            dayTitle = dayTitle,
            streakDays = streak,
            doneToday = done,
            totalToday = total,
            percentToday = pct,
            sortedTasks = sortedTasks,
            nextTaskText = nextText
        )
    }

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildCompactViews(context: Context, s: TodayWidgetSnapshot): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_compact)
        rv.setTextViewText(R.id.widget_compact_title, s.dayTitle)
        rv.setTextViewText(R.id.widget_compact_streak, "🔥 ${s.streakDays}d")
        rv.setTextViewText(R.id.widget_compact_percent, "${s.percentToday}%")
        rv.setTextViewText(R.id.widget_compact_count, "${s.doneToday}/${s.totalToday} việc")
        rv.setProgressBar(R.id.widget_compact_progress, 100, s.percentToday, false)
        rv.setTextViewText(R.id.widget_compact_next, s.nextTaskText)
        rv.setOnClickPendingIntent(R.id.widget_compact_root, openAppIntent(context, 7101))
        return rv
    }

    private fun buildMediumViews(context: Context, s: TodayWidgetSnapshot): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_medium)
        rv.setTextViewText(R.id.widget_medium_title, s.dayTitle)
        rv.setTextViewText(
            R.id.widget_medium_subtitle,
            "Tuần ${s.currentWeek} • ${s.doneToday}/${s.totalToday} việc (${s.percentToday}%)"
        )
        rv.setTextViewText(R.id.widget_medium_streak, "🔥 ${s.streakDays}d")
        rv.setProgressBar(R.id.widget_medium_progress, 100, s.percentToday, false)

        val openApp = openAppIntent(context, 7201)
        rv.setOnClickPendingIntent(R.id.widget_medium_header, openApp)
        rv.setOnClickPendingIntent(R.id.widget_medium_empty, openApp)
        rv.setOnClickPendingIntent(R.id.widget_medium_footer, openApp)

        val refreshIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            7299,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.widget_medium_refresh, refreshPending)

        if (s.sortedTasks.isEmpty()) {
            rv.setViewVisibility(R.id.widget_medium_empty, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_medium_list, View.GONE)
            rv.setViewVisibility(R.id.widget_medium_footer, View.GONE)
        } else {
            rv.setViewVisibility(R.id.widget_medium_empty, View.GONE)
            rv.setViewVisibility(R.id.widget_medium_list, View.VISIBLE)

            val primaryColor = ContextCompat.getColor(context, R.color.widget_text_primary)
            val secondaryColor = ContextCompat.getColor(context, R.color.widget_text_secondary)

            val visibleCount = s.sortedTasks.size.coerceAtMost(ROW_IDS.size)
            for (i in ROW_IDS.indices) {
                if (i < visibleCount) {
                    val task = s.sortedTasks[i]
                    rv.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                    rv.setTextViewText(TITLE_IDS[i], task.title)
                    rv.setTextViewText(META_IDS[i], "${task.start} – ${task.end} • ${task.category.label} (+${task.points}đ)")

                    rv.setTextColor(TITLE_IDS[i], if (task.done) secondaryColor else primaryColor)
                    val strikeFlags = if (task.done) {
                        Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
                    } else {
                        Paint.ANTI_ALIAS_FLAG
                    }
                    rv.setInt(TITLE_IDS[i], "setPaintFlags", strikeFlags)

                    rv.setInt(
                        CHECK_BOX_IDS[i],
                        "setBackgroundResource",
                        if (task.done) R.drawable.widget_check_checked else R.drawable.widget_check_unchecked
                    )
                    rv.setViewVisibility(CHECK_ICON_IDS[i], if (task.done) View.VISIBLE else View.GONE)

                    val toggleIntent = Intent(context, WidgetActionReceiver::class.java).apply {
                        action = ACTION_TOGGLE_TASK
                        putExtra(EXTRA_EMAIL, s.email)
                        putExtra(EXTRA_TASK_ID, task.id)
                    }
                    val togglePending = PendingIntent.getBroadcast(
                        context,
                        7300 + i,
                        toggleIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    rv.setOnClickPendingIntent(CHECK_BOX_IDS[i], togglePending)
                    rv.setOnClickPendingIntent(ROW_TEXT_IDS[i], openApp)
                } else {
                    rv.setViewVisibility(ROW_IDS[i], View.GONE)
                }
            }

            val remaining = s.sortedTasks.size - visibleCount
            if (remaining > 0) {
                rv.setViewVisibility(R.id.widget_medium_footer, View.VISIBLE)
                rv.setTextViewText(R.id.widget_medium_footer, "Xem thêm $remaining việc nữa →")
            } else {
                rv.setViewVisibility(R.id.widget_medium_footer, View.GONE)
            }
        }
        return rv
    }
}

class CompactProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateAllBlocking(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class MediumTasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateAllBlocking(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val extraEmail = intent.getStringExtra(WidgetUpdater.EXTRA_EMAIL)
        val extraTaskId = intent.getStringExtra(WidgetUpdater.EXTRA_TASK_ID)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (action == WidgetUpdater.ACTION_TOGGLE_TASK && !extraTaskId.isNullOrBlank()) {
                    val prefs = PreferencesManager(appContext)
                    val db = AppDatabase.getInstance(appContext)
                    val repo = ScheduleRepository(appContext, db.scheduleDao(), prefs)
                    val email = extraEmail ?: prefs.getActiveEmailOnce()
                    val bundle = repo.getBundleOnce(email)
                    val task = bundle?.tasks?.firstOrNull { it.id == extraTaskId }
                    if (bundle != null && task != null && DateUtils.isTodayWeekDay(bundle.baseMondayIso, task.week, task.day)) {
                        repo.upsertTask(bundle.email, task.copy(done = !task.done, madeUp = false))
                        NotificationScheduler.rescheduleAll(appContext)
                    }
                }
                WidgetUpdater.updateAllBlocking(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
