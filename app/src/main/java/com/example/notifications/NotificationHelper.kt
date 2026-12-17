package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ScheduleTask

object NotificationHelper {
    const val CHANNEL_TASKS = "channel_tasks"
    const val CHANNEL_STREAK = "channel_streak"

    const val ACTION_MARK_TASK_DONE = "com.example.notifications.ACTION_MARK_TASK_DONE"
    const val EXTRA_EMAIL = "extra_email"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"

    const val STREAK_NOTIFICATION_ID = 9001

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val taskChannel = NotificationChannel(
            CHANNEL_TASKS,
            "🌸 Nhắc lịch công việc",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Psst... Có việc đang chờ cậu đó! Nhắc trước hoặc đúng giờ bắt đầu."
            enableVibration(true)
        }

        val streakChannel = NotificationChannel(
            CHANNEL_STREAK,
            "💗 Nhắc giữ chuỗi Streak",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Đừng quên nhiệm vụ hôm nay nhaaa~ Giữ vững mốc 80% mỗi ngày."
            enableVibration(true)
        }

        manager.createNotificationChannel(taskChannel)
        manager.createNotificationChannel(streakChannel)
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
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

    fun showTaskNotification(
        context: Context,
        email: String,
        task: ScheduleTask,
        leadMinutes: Int,
        canQuickCompleteToday: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val notifId = 10_000 + (task.id.hashCode() and 0x0FFFFFFF)
        val hook = AnimeCopy.taskReminderHook(task.id.hashCode(), leadMinutes)
        val timingLabel = if (leadMinutes > 0) "Còn $leadMinutes phút nữa" else "Đến giờ rồi nè"
        val title = "🌸 $hook"
        val body = "${task.title} • $timingLabel (${task.start} – ${task.end}) • ${task.category.label} (+${task.points}đ). Ganbatte!"

        val builder = NotificationCompat.Builder(context, CHANNEL_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, notifId))

        if (canQuickCompleteToday && !task.done) {
            val doneIntent = Intent(context, TaskReminderReceiver::class.java).apply {
                action = ACTION_MARK_TASK_DONE
                putExtra(EXTRA_EMAIL, email)
                putExtra(EXTRA_TASK_ID, task.id)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                notifId + 1,
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "✓ Hoàn thành!", donePending)
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showStreakNotification(
        context: Context,
        streakDays: Int,
        doneToday: Int,
        totalToday: Int,
        percentToday: Int,
        neededFor80: Int
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val (title, body) = if (percentToday < 80) {
            val streakLabel = if (streakDays > 0) "chuỗi $streakDays ngày" else "chuỗi ngày kỷ luật"
            "🌸 Nee nee~ Cậu định bỏ cuộc thật sao?" to
                "Đừng quên nhiệm vụ hôm nay nhaaa~ $streakLabel đang ở $percentToday% ($doneToday/$totalToday việc). Một chút cố gắng nữa thôi, thêm $neededFor80 việc để đạt 80%! Ganbatte!"
        } else {
            val remaining = (totalToday - doneToday).coerceAtLeast(0)
            if (remaining > 0) {
                "💗 Sugoiii! Cậu làm tốt lắm đó! ($percentToday%)" to
                    "Ehehe~ Tớ tự hào về cậu đó! Chuỗi $streakDays ngày an toàn rồi, còn $remaining việc nữa là Mission complete 100% nè~"
            } else {
                "💗 Mission complete! Senpai thật đỉnh!" to
                    "Yattaaa! Đạt 100% công việc hôm nay và giữ vững chuỗi $streakDays ngày rồi đó~ Ehehe~ Tớ tự hào về cậu đó!"
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_STREAK)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, STREAK_NOTIFICATION_ID))

        try {
            NotificationManagerCompat.from(context).notify(STREAK_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun sendTestNotifications(context: Context, streakDays: Int, doneToday: Int, totalToday: Int) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val taskBody = "Đến giờ hoạt động rồi đó! (Deep Work 25 phút) — Nhắc việc vẫn kêu kể cả khi cậu thoát app nha~ Ganbatte!"
        val taskBuilder = NotificationCompat.Builder(context, CHANNEL_TASKS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🌸 Psst... Có việc đang chờ cậu đó!")
            .setContentText(taskBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(taskBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, 8801))

        val pct = if (totalToday > 0) kotlin.math.round((doneToday * 100f) / totalToday).toInt() else 0
        val needed = if (totalToday > 0) (kotlin.math.ceil(totalToday * 0.8).toInt() - doneToday).coerceAtLeast(1) else 1
        val streakTitle = if (totalToday > 0 && pct >= 80) {
            "💗 Sugoiii! Cậu làm tốt lắm đó!"
        } else {
            "🌸 Đừng quên nhiệm vụ hôm nay nhaaa~"
        }
        val streakBody = if (totalToday > 0) {
            if (pct < 80) {
                "Nee nee~ Chuỗi $streakDays ngày đang ở $doneToday/$totalToday việc ($pct%). Một chút cố gắng nữa thôi, thêm $needed việc để đạt 80%! Ganbatte!"
            } else {
                "Ehehe~ Tớ tự hào về cậu đó! Hôm nay đã đạt $doneToday/$totalToday việc ($pct%) và giữ vững chuỗi $streakDays ngày rồi nè~"
            }
        } else {
            "Hôm nay cũng cùng nhau cố gắng nhé! Chuỗi hiện tại: $streakDays ngày — tớ sẽ nhắc cậu đúng giờ đã cài nha~"
        }

        val streakBuilder = NotificationCompat.Builder(context, CHANNEL_STREAK)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(streakTitle)
            .setContentText(streakBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(streakBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent(context, 8802))

        try {
            NotificationManagerCompat.from(context).notify(8801, taskBuilder.build())
            NotificationManagerCompat.from(context).notify(8802, streakBuilder.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelNotification(context: Context, notifId: Int) {
        try {
            NotificationManagerCompat.from(context).cancel(notifId)
        } catch (_: Throwable) {
        }
    }
}
