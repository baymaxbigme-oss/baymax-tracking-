package com.example.ui.modals

import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CustomReward
import com.example.model.Milestone
import com.example.model.ScheduleTask
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.ui.components.EmojiOrImageIcon
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SkyMakeup
import com.example.ui.theme.VioletBonus
import com.example.util.DateUtils
import kotlinx.coroutines.launch
import java.util.Locale

private val QUICK_EMOJIS = listOf("🎁", "☕", "🧋", "🎬", "🎮", "🍰", "🏆", "📚", "🎧", "✈️", "🌸", "💎", "🍜", "🔥", "⭐", "🎯")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorDialog(
    editingTask: ScheduleTask?,
    totalWeeks: Int,
    baseMondayIso: String,
    initialWeek: Int,
    initialDay: Int,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        week: Int,
        day: Int,
        start: String,
        end: String,
        category: TaskCategory,
        priority: TaskPriority,
        points: Int,
        repeatWeekdays: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAppThemeTokens.current

    var title by remember { mutableStateOf(editingTask?.title ?: "") }
    var week by remember { mutableIntStateOf(editingTask?.week ?: initialWeek) }
    var day by remember { mutableIntStateOf(editingTask?.day ?: initialDay) }
    var start by remember { mutableStateOf(editingTask?.start ?: "09:00") }
    var end by remember { mutableStateOf(editingTask?.end ?: "10:00") }
    var category by remember { mutableStateOf(editingTask?.category ?: TaskCategory.WORK) }
    var priority by remember { mutableStateOf(editingTask?.priority ?: TaskPriority.MEDIUM) }
    var pointsText by remember { mutableStateOf((editingTask?.points ?: 20).toString()) }
    var repeatWeekdays by remember { mutableStateOf(false) }

    var weekExp by remember { mutableStateOf(false) }
    var dayExp by remember { mutableStateOf(false) }
    var catExp by remember { mutableStateOf(false) }
    var prioExp by remember { mutableStateOf(false) }

    fun pickTime(current: String, onPicked: (String) -> Unit) {
        val parts = current.split(":").mapNotNull { it.toIntOrNull() }
        val h = parts.getOrElse(0) { 9 }
        val m = parts.getOrElse(1) { 0 }
        TimePickerDialog(context, { _, pickedH, pickedM ->
            onPicked(String.format(Locale.US, "%02d:%02d", pickedH, pickedM))
        }, h, m, true).show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingTask != null) "Chỉnh sửa công việc" else "Thêm công việc mới",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên công việc") },
                    placeholder = { Text("Ví dụ: Học tiếng Anh 45 phút") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = weekExp,
                        onExpandedChange = { weekExp = !weekExp },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "Tuần $week",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tuần") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = weekExp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = weekExp, onDismissRequest = { weekExp = false }) {
                            for (w in 1..totalWeeks) {
                                DropdownMenuItem(text = { Text("Tuần $w") }, onClick = { week = w; weekExp = false })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = dayExp,
                        onExpandedChange = { dayExp = !dayExp },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        val dt = DateUtils.getDateForWeekDay(baseMondayIso, week, day)
                        OutlinedTextField(
                            value = "${DateUtils.DAY_FULL_NAMES[day]} (${DateUtils.formatShortDate(dt)})",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Ngày") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayExp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = dayExp, onDismissRequest = { dayExp = false }) {
                            for (d in 0..6) {
                                val dDate = DateUtils.getDateForWeekDay(baseMondayIso, week, d)
                                DropdownMenuItem(
                                    text = { Text("${DateUtils.DAY_FULL_NAMES[d]} (${DateUtils.formatShortDate(dDate)})") },
                                    onClick = { day = d; dayExp = false }
                                )
                            }
                        }
                    }
                }

                if (editingTask == null) {
                    Surface(
                        onClick = { repeatWeekdays = !repeatWeekdays },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Checkbox(checked = repeatWeekdays, onCheckedChange = { repeatWeekdays = it })
                            Text("Lặp lại cho cả Thứ 2 – Thứ 6 trong tuần này", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { pickTime(start) { start = it } },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Column {
                                Text("Bắt đầu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(start, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        onClick = { pickTime(end) { end = it } },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Column {
                                Text("Kết thúc", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(end, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catExp,
                    onExpandedChange = { catExp = !catExp }
                ) {
                    OutlinedTextField(
                        value = category.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Nhóm công việc") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExp) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = catExp, onDismissRequest = { catExp = false }) {
                        TaskCategory.entries.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat.label) }, onClick = { category = cat; catExp = false })
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = prioExp,
                        onExpandedChange = { prioExp = !prioExp },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        OutlinedTextField(
                            value = priority.badgeText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Ưu tiên") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prioExp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = prioExp, onDismissRequest = { prioExp = false }) {
                            TaskPriority.entries.forEach { p ->
                                DropdownMenuItem(text = { Text(p.badgeText) }, onClick = { priority = p; prioExp = false })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Điểm") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                val pts = pointsText.toIntOrNull() ?: 20
                                onSave(editingTask?.id, title, week, day, start, end, category, priority, pts, repeatWeekdays)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_task_button")
                    ) {
                        Text("Lưu công việc", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestoneEditorDialog(
    editingMilestone: Milestone?,
    canDelete: Boolean,
    onPickCustomIcon: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (id: String?, percent: Int, emoji: String, customImagePath: String, title: String, desc: String, bonusTip: String) -> Unit,
    onDelete: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var percentText by remember { mutableStateOf((editingMilestone?.percent ?: 50).toString()) }
    var emoji by remember { mutableStateOf(editingMilestone?.emoji ?: "🎯") }
    var customImagePath by remember { mutableStateOf(editingMilestone?.customImagePath ?: "") }
    var title by remember { mutableStateOf(editingMilestone?.title ?: "") }
    var desc by remember { mutableStateOf(editingMilestone?.desc ?: "") }
    var bonusTip by remember { mutableStateOf(editingMilestone?.bonusTip ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onPickCustomIcon(uri)
                if (!saved.isNullOrBlank()) customImagePath = saved
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (editingMilestone != null) "Chỉnh sửa mốc thưởng" else "Thêm mốc thưởng mới", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = percentText,
                        onValueChange = { percentText = it.filter { c -> c.isDigit() } },
                        label = { Text("Mốc (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4); customImagePath = "" },
                        label = { Text("Biểu tượng") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = AmberReward.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                        EmojiOrImageIcon(emoji = emoji, customImagePath = customImagePath, modifier = Modifier.size(40.dp), fontSizeSp = 20)
                    }
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tải ảnh icon", style = MaterialTheme.typography.labelMedium)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_EMOJIS.forEach { em ->
                        Surface(
                            onClick = { emoji = em; customImagePath = "" },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Text(em, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên phần thưởng mốc") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Nội dung thưởng") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bonusTip, onValueChange = { bonusTip = it }, label = { Text("Lời nhắn khi mở khóa") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (editingMilestone != null && canDelete) {
                        TextButton(onClick = { onDelete(editingMilestone.id); onDismiss() }) {
                            Text("Xóa mốc", color = LocalAppThemeTokens.current.dangerText, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row {
                        TextButton(onClick = onDismiss) { Text("Hủy") }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSave(editingMilestone?.id, percentText.toIntOrNull() ?: 50, emoji, customImagePath, title, desc, bonusTip)
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberReward, contentColor = Color(0xFF0F172A)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Lưu mốc", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardEditorDialog(
    editingReward: CustomReward?,
    onPickCustomIcon: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (id: String?, emoji: String, customImagePath: String, title: String, desc: String, cost: Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(editingReward?.title ?: "") }
    var desc by remember { mutableStateOf(editingReward?.desc ?: "") }
    var emoji by remember { mutableStateOf(editingReward?.emoji ?: "🎁") }
    var customImagePath by remember { mutableStateOf(editingReward?.customImagePath ?: "") }
    var costText by remember { mutableStateOf((editingReward?.cost ?: 60).toString()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = onPickCustomIcon(uri)
                if (!saved.isNullOrBlank()) customImagePath = saved
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (editingReward != null) "Chỉnh sửa phần thưởng" else "Thêm phần thưởng mới", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên phần thưởng") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Mô tả ngắn") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(4); customImagePath = "" }, label = { Text("Biểu tượng") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = costText, onValueChange = { costText = it.filter { c -> c.isDigit() } }, label = { Text("Điểm đổi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = VioletBonus.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                        EmojiOrImageIcon(emoji = emoji, customImagePath = customImagePath, modifier = Modifier.size(40.dp), fontSizeSp = 20)
                    }
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tải ảnh icon", style = MaterialTheme.typography.labelMedium)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_EMOJIS.forEach { em ->
                        Surface(onClick = { emoji = em; customImagePath = "" }, shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(40.dp)) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { Text(em, fontSize = 18.sp) }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(editingReward?.id, emoji, customImagePath, title, desc, costText.toIntOrNull() ?: 60)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletBonus, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Lưu phần thưởng", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun TemplatesDialog(
    selectedWeek: Int,
    onDismiss: () -> Unit,
    onApplyTemplate: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LocalAppThemeTokens.current.successText)
                        Text("Mẫu lịch trình nhanh", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }
                Text("Chọn một mẫu để thêm nhanh vào Tuần $selectedWeek:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                listOf(
                    Triple("deepwork", "💼 Tuần làm việc sâu (Deep Work)", "Tập trung sáng 2h mỗi ngày T2–T6, xử lý email chiều và tổng kết thứ 6."),
                    Triple("study", "📚 Tuần ôn thi & Học tập", "Luyện đề buổi sáng, ôn thẻ ghi nhớ buổi tối và thi thử cuối tuần."),
                    Triple("wellness", "🌿 Xây dựng thói quen lành mạnh", "Vận động sáng, thư giãn buổi tối và đọc sách không màn hình.")
                ).forEach { (key, title, desc) ->
                    Surface(
                        onClick = { onApplyTemplate(key); onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmResetWeekDialog(
    selectedWeek: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = RoseAlert.copy(alpha = 0.14f), modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = LocalAppThemeTokens.current.dangerText, modifier = Modifier.padding(8.dp))
                    }
                    Text("Đặt lại Tuần $selectedWeek?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("Toàn bộ dấu tick hoàn thành và mốc thưởng của tuần này sẽ quay về 0%. Danh sách công việc vẫn được giữ nguyên.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseAlert, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Xác nhận đặt lại", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun ConfirmMakeupDialog(
    task: ScheduleTask,
    baseMondayIso: String,
    availableCredits: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val dateStr = DateUtils.formatShortDate(DateUtils.getDateForWeekDay(baseMondayIso, task.week, task.day))
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🔄", fontSize = 24.sp)
                    Text("Hoàn thành bù công việc?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Bạn đang có $availableCredits Lượt bù từ việc hoàn thành hôm nay. Dùng 1 Lượt bù để hoàn thành bù cho \"${task.title}\" (ngày $dateStr)?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Dùng 1 Lượt bù", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
