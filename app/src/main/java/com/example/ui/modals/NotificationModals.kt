package com.example.ui.modals

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.NotificationSettings
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import java.util.Locale

private val LEAD_TIME_OPTIONS = listOf(
    0 to "Đúng giờ",
    5 to "Trước 5p",
    10 to "Trước 10p",
    15 to "Trước 15p",
    30 to "Trước 30p"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsDialog(
    settings: NotificationSettings,
    hasPermission: Boolean,
    scheduledTaskCount: Int,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onUpdateSettings: ((NotificationSettings) -> NotificationSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = tokens.accentText)
                        Text("Nhắc nhở & Streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                if (!hasPermission) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoseAlert.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ehhh?! Chưa có quyền gửi thông báo nè 🥺",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.dangerText
                            )
                            Text(
                                text = "Cấp quyền để tớ nhắc cậu làm việc và giữ chuỗi Streak ngay cả khi thoát app nha~",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRequestPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("grant_notification_permission_button")
                                ) {
                                    Text("Cấp quyền ngay", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenSystemSettings,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Cài đặt máy")
                                }
                            }
                        }
                    }
                }

                // Master Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.glassSubSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Thông báo nền khi thoát app",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (settings.notificationsEnabled) {
                                    "🌸 Đã sẵn sàng $scheduledTaskCount lời nhắc sắp tới nè~"
                                } else {
                                    "Ara ara~ Đang tạm tắt toàn bộ nhắc nhở"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.notificationsEnabled) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked && !hasPermission) onRequestPermission()
                                onUpdateSettings { it.copy(notificationsEnabled = checked) }
                            },
                            modifier = Modifier.testTag("notif_master_switch")
                        )
                    }
                }

                // Task Lead Time Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Nhắc trước giờ bắt đầu công việc",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LEAD_TIME_OPTIONS.forEach { (mins, label) ->
                            val selected = settings.taskLeadMinutes == mins
                            Surface(
                                onClick = {
                                    onUpdateSettings { it.copy(taskLeadMinutes = mins) }
                                },
                                enabled = settings.notificationsEnabled,
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lead_time_chip_$mins")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                // Streak Daily Reminder Section
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberReward.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, AmberReward.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = tokens.warningText,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column {
                                    Text(
                                        text = "Nhắc giữ chuỗi Streak (≥80%)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Kiểm tra tiến độ mỗi ngày và nhắc nếu chưa đủ 80%.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.streakReminderEnabled,
                                enabled = settings.notificationsEnabled,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { it.copy(streakReminderEnabled = checked) }
                                },
                                modifier = Modifier.testTag("notif_streak_switch")
                            )
                        }

                        if (settings.streakReminderEnabled && settings.notificationsEnabled) {
                            val formattedTime = String.format(
                                Locale.US,
                                "%02d:%02d",
                                settings.streakReminderHour,
                                settings.streakReminderMinute
                            )
                            Surface(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            onUpdateSettings {
                                                it.copy(streakReminderHour = h, streakReminderMinute = m)
                                            }
                                        },
                                        settings.streakReminderHour,
                                        settings.streakReminderMinute,
                                        true
                                    ).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("streak_time_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Giờ nhắc hằng ngày",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tokens.accentText
                                    )
                                }
                            }
                        }
                    }
                }

                // Test Notification Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("test_notification_button")
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gửi thử ngay", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("close_notifications_dialog_button")
                    ) {
                        Text("Xong", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
