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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.viewmodel.DuplicateConflictMode
import com.example.viewmodel.DuplicatePreview
import kotlinx.coroutines.launch
import java.util.Locale

private val QUICK_EMOJIS = listOf("🎁", "☕", "🧋", "🎬", "🎮", "🍰", "🏆", "📚", "🎧", "✈️", "🌸", "💎", "🍜", "🔥", "⭐", "🎯")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    editingTask: ScheduleTask?,
    matchingCountInWeek: Int,
    totalWeeks: Int,
    baseMondayIso: String,
    initialWeek: Int,
    initialDay: Int,
    onDismiss: () -> Unit,
    onDelete: (task: ScheduleTask, deleteMatchingInWeek: Boolean) -> Unit,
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
        selectedDays: Set<Int>,
        overwriteDuplicates: Boolean,
        applyToMatchingInWeek: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAppThemeTokens.current

    var title by remember { mutableStateOf(editingTask?.title ?: "") }
    var week by remember { mutableIntStateOf(editingTask?.week ?: initialWeek) }
    var day by remember { mutableIntStateOf(editingTask?.day ?: initialDay) }
    var selectedDays by remember { mutableStateOf(setOf(editingTask?.day ?: initialDay)) }
    var overwriteDuplicates by remember { mutableStateOf(true) }
    var applyToMatching by remember { mutableStateOf(false) }
    var deleteMatching by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var start by remember { mutableStateOf(editingTask?.start ?: "09:00") }
    var end by remember { mutableStateOf(editingTask?.end ?: "10:00") }
    var category by remember { mutableStateOf(editingTask?.category ?: TaskCategory.WORK) }
    var priority by remember { mutableStateOf(editingTask?.priority ?: TaskPriority.MEDIUM) }
    var pointsText by remember { mutableStateOf((editingTask?.points ?: 20).toString()) }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                    if (editingTask != null) {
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
                }

                // Multi-day selector when adding a task
                if (editingTask == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Chọn các ngày trong tuần (T2–CN)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (d in 0..6) {
                                val isSelected = d in selectedDays
                                Surface(
                                    onClick = {
                                        selectedDays = if (isSelected && selectedDays.size > 1) {
                                            selectedDays - d
                                        } else {
                                            selectedDays + d
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) tokens.accentPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("task_day_chip_$d")
                                ) {
                                    Text(
                                        text = DateUtils.DAY_LABELS[d],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "1 ngày" to setOf(initialDay),
                                "T2–T6" to setOf(0, 1, 2, 3, 4),
                                "Cuối tuần" to setOf(5, 6),
                                "Cả tuần" to (0..6).toSet()
                            ).forEach { (label, preset) ->
                                val active = selectedDays == preset
                                Surface(
                                    onClick = { selectedDays = preset },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) tokens.accentPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { overwriteDuplicates = !overwriteDuplicates },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Checkbox(checked = overwriteDuplicates, onCheckedChange = { overwriteDuplicates = it })
                                Text(
                                    "Ghi đè nếu đã có việc trùng tên & giờ bắt đầu",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else if (matchingCountInWeek > 0) {
                    Surface(
                        onClick = { applyToMatching = !applyToMatching },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.accentSoftBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Checkbox(checked = applyToMatching, onCheckedChange = { applyToMatching = it })
                            Text(
                                "Áp dụng thay đổi cho cả $matchingCountInWeek bản sao trùng tên & giờ trong tuần",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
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

                // Inline delete confirmation for editing existing tasks
                if (editingTask != null && confirmDelete) {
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
                                "Xác nhận xóa công việc?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.dangerText
                            )
                            if (matchingCountInWeek > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = deleteMatching, onCheckedChange = { deleteMatching = it })
                                    Text(
                                        "Xóa đồng thời cả $matchingCountInWeek bản sao trong tuần này",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { confirmDelete = false }) { Text("Giữ lại") }
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        onDelete(editingTask, deleteMatching)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("confirm_delete_task_button")
                                ) {
                                    Text(if (deleteMatching && matchingCountInWeek > 0) "Xóa tất cả" else "Xóa việc", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (editingTask != null && !confirmDelete) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = tokens.dangerText),
                            modifier = Modifier.testTag("task_editor_delete_button")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xóa")
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss) { Text("Hủy") }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val pts = pointsText.toIntOrNull() ?: 20
                                    onSave(
                                        editingTask?.id,
                                        title,
                                        week,
                                        day,
                                        start,
                                        end,
                                        category,
                                        priority,
                                        pts,
                                        if (editingTask == null) selectedDays else setOf(day),
                                        overwriteDuplicates,
                                        applyToMatching
                                    )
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DuplicateWeekDialog(
    sourceWeekInitial: Int,
    totalWeeks: Int,
    tasksInWeek: (Int) -> List<ScheduleTask>,
    onPreview: (src: Int, dst: Int, days: Set<Int>, mode: DuplicateConflictMode) -> DuplicatePreview,
    onConfirm: (src: Int, dst: Int, days: Set<Int>, mode: DuplicateConflictMode) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    var srcWeek by remember { mutableIntStateOf(sourceWeekInitial) }
    var targetWeek by remember { mutableIntStateOf(sourceWeekInitial + 1) }
    var srcExp by remember { mutableStateOf(false) }
    var dstExp by remember { mutableStateOf(false) }

    val daysWithTasks = remember(srcWeek) {
        tasksInWeek(srcWeek).map { it.day }.toSet().ifEmpty { (0..6).toSet() }
    }
    var selectedDays by remember(srcWeek) { mutableStateOf(daysWithTasks) }
    var conflictMode by remember { mutableStateOf(DuplicateConflictMode.OVERWRITE) }

    val preview = remember(srcWeek, targetWeek, selectedDays, conflictMode) {
        onPreview(srcWeek, targetWeek, selectedDays, conflictMode)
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = tokens.accentText)
                        Text("Nhân bản tuần nâng cao", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = srcExp, onExpandedChange = { srcExp = !srcExp }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = "Tuần $srcWeek",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Từ tuần") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = srcExp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = srcExp, onDismissRequest = { srcExp = false }) {
                            for (w in 1..totalWeeks) {
                                DropdownMenuItem(text = { Text("Tuần $w") }, onClick = {
                                    srcWeek = w
                                    if (targetWeek == w) targetWeek = w + 1
                                    srcExp = false
                                })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(expanded = dstExp, onExpandedChange = { dstExp = !dstExp }, modifier = Modifier.weight(1f)) {
                        val targetLabel = if (targetWeek > totalWeeks) "Tuần $targetWeek (Mới)" else "Tuần $targetWeek"
                        OutlinedTextField(
                            value = targetLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sang tuần") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dstExp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = dstExp, onDismissRequest = { dstExp = false }) {
                            for (w in 1..(totalWeeks + 1)) {
                                val lbl = if (w > totalWeeks) "Tuần $w (Tạo mới)" else "Tuần $w"
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { targetWeek = w; dstExp = false })
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chọn các thứ cần nhân bản", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (d in 0..6) {
                            val selected = d in selectedDays
                            Surface(
                                onClick = {
                                    selectedDays = if (selected) selectedDays - d else selectedDays + d
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dup_day_chip_$d")
                            ) {
                                Text(
                                    text = DateUtils.DAY_LABELS[d],
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Có việc" to daysWithTasks, "T2–T6" to setOf(0, 1, 2, 3, 4), "Cả tuần" to (0..6).toSet()).forEach { (label, preset) ->
                            Surface(
                                onClick = { selectedDays = preset },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Khi có việc trùng lặp ở Tuần $targetWeek", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    DuplicateConflictMode.entries.forEach { mode ->
                        val active = conflictMode == mode
                        Surface(
                            onClick = { conflictMode = mode },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (active) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dup_mode_${mode.name}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) tokens.accentText else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Live Preview Summary
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSuccess.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            srcWeek == targetWeek -> "⚠️ Hãy chọn tuần đích khác tuần nguồn nha~"
                            preview.totalSelected == 0 -> "Chưa có công việc nào ở các thứ đã chọn."
                            conflictMode == DuplicateConflictMode.OVERWRITE -> "Sẽ chép ${preview.willCopyCount} việc • Ghi đè ${preview.conflictCount} việc trùng."
                            conflictMode == DuplicateConflictMode.SKIP -> "Sẽ chép ${preview.willCopyCount} việc • Bỏ qua ${preview.conflictCount} việc trùng."
                            else -> "Sẽ thêm mới toàn bộ ${preview.willCopyCount} việc (giữ cả việc cũ)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.successText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Hủy") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirm(srcWeek, targetWeek, selectedDays, conflictMode)
                            onDismiss()
                        },
                        enabled = srcWeek != targetWeek && selectedDays.isNotEmpty() && preview.totalSelected > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_duplicate_week_button")
                    ) {
                        Text("Nhân bản ngay", fontWeight = FontWeight.Bold)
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
