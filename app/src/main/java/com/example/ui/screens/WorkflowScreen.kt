package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfileBundle
import com.example.model.ScheduleTask
import com.example.model.TaskStep
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanWorkflow
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowSection(
    bundle: ProfileBundle,
    weekFilter: Int?,
    selectedTaskId: String,
    onBackToSchedule: () -> Unit,
    onWeekFilterChange: (Int?) -> Unit,
    onSelectTask: (String) -> Unit,
    onAddStep: (String, String) -> Unit,
    onAddQuickThreeSteps: (String) -> Unit,
    onToggleStep: (ScheduleTask, TaskStep) -> Unit,
    onMoveStep: (ScheduleTask, TaskStep, Int) -> Unit,
    onDeleteStep: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val filteredTasks = remember(bundle.tasks, weekFilter) {
        if (weekFilter == null) bundle.tasks else bundle.tasks.filter { it.week == weekFilter }
    }
    val selectedTask = remember(filteredTasks, selectedTaskId) {
        filteredTasks.firstOrNull { it.id == selectedTaskId }
    }

    var weekMenuExpanded by remember { mutableStateOf(false) }
    var taskMenuExpanded by remember { mutableStateOf(false) }
    var stepInput by remember { mutableStateOf("") }

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanWorkflow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyanWorkflow.copy(alpha = 0.3f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, tint = tokens.infoText)
                    }
                }
                Column {
                    Text("Quy trình & Tiến độ Công việc", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Chọn một công việc cụ thể để chia nhỏ thành từng bước quy trình và theo dõi % hoàn thành.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onBackToSchedule,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("workflow_back_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại Lịch trình", modifier = Modifier.size(16.dp))
                    Text("Quay lại Lịch trình", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        Spacer(Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tokens.glassSubSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = weekMenuExpanded,
                    onExpandedChange = { weekMenuExpanded = !weekMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = weekFilter?.let { "Tuần $it" } ?: "Tất cả các tuần",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("LỌC THEO TUẦN") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = weekMenuExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = weekMenuExpanded, onDismissRequest = { weekMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Tất cả các tuần") },
                            onClick = {
                                onWeekFilterChange(null)
                                weekMenuExpanded = false
                            }
                        )
                        for (w in 1..bundle.totalWeeks) {
                            DropdownMenuItem(
                                text = { Text("Tuần $w") },
                                onClick = {
                                    onWeekFilterChange(w)
                                    weekMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = taskMenuExpanded,
                    onExpandedChange = { taskMenuExpanded = !taskMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedTask?.let { "[Tuần ${it.week} • ${DateUtils.DAY_LABELS[it.day]}] ${it.title}" } ?: "-- Vui lòng chọn công việc --",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("CHỌN CÔNG VIỆC CẦN THEO DÕI QUY TRÌNH") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = taskMenuExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("workflow_task_dropdown")
                    )
                    ExposedDropdownMenu(expanded = taskMenuExpanded, onDismissRequest = { taskMenuExpanded = false }) {
                        filteredTasks.forEach { t ->
                            val doneSteps = t.steps.count { it.done }
                            val stepInfo = if (t.steps.isNotEmpty()) " ($doneSteps/${t.steps.size} bước)" else ""
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "[Tuần ${t.week} • ${DateUtils.DAY_LABELS[t.day]}] ${t.title}$stepInfo",
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    onSelectTask(t.id)
                                    taskMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (selectedTask == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.glassSubSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 32.dp, horizontal = 16.dp)
                ) {
                    Text("📋", fontSize = 34.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Chưa chọn công việc nào", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Bạn cần chọn một công việc ở danh sách phía trên thì mới có thể tạo các bước quy trình và theo dõi tiến độ cho công việc đó.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val steps = remember(selectedTask.steps) { selectedTask.steps.sortedBy { it.sortOrder } }
            val total = steps.size
            val done = steps.count { it.done }
            val pct = if (total == 0) 0 else Math.round((done * 100f) / total)
            val animatedPct = animateFloatAsState(
                targetValue = (pct / 100f).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                label = "workflow_progress"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyanWorkflow.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, CyanWorkflow.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tuần ${selectedTask.week} • ${DateUtils.DAY_FULL_NAMES[selectedTask.day]} • ${selectedTask.category.label} • ${selectedTask.start}–${selectedTask.end}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.infoText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedTask.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = tokens.infoText,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "$done/$total bước hoàn thành",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val progressGradient = remember(tokens.accentPrimary) {
                        listOf(CyanWorkflow, tokens.accentPrimary)
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        val f = animatedPct.value
                        if (f > 0.002f) {
                            val w = (size.width * f).coerceAtMost(size.width)
                            val r = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(progressGradient, startX = 0f, endX = w),
                                topLeft = Offset.Zero,
                                size = Size(w, size.height),
                                cornerRadius = r
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = stepInput,
                onValueChange = { stepInput = it },
                placeholder = { Text("Nhập tên bước quy trình mới (vd: Bước 1: Chuẩn bị tài liệu)...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workflow_step_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (stepInput.isNotBlank()) {
                            onAddStep(selectedTask.id, stepInput)
                            stepInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E7490), contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("workflow_add_step_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Thêm bước", fontWeight = FontWeight.Bold)
                }

                Surface(
                    onClick = { onAddQuickThreeSteps(selectedTask.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = CyanWorkflow.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CyanWorkflow.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("workflow_quick_template_button")
                ) {
                    Text(
                        text = "⚡ Mẫu 3 bước",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.infoText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (steps.isEmpty()) {
                Text(
                    text = "Công việc này chưa có bước quy trình nào. Hãy nhập bước đầu tiên ở trên hoặc bấm \"⚡ Mẫu 3 bước\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { idx, step ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (step.done) EmeraldSuccess.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (step.done) EmeraldSuccess.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                IconButton(onClick = { onToggleStep(selectedTask, step) }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (step.done) EmeraldSuccess else Color.Transparent)
                                            .border(2.dp, if (step.done) EmeraldSuccess else CyanWorkflow, RoundedCornerShape(7.dp))
                                    ) {
                                        if (step.done) Icon(Icons.Default.Check, contentDescription = "Hoàn thành", tint = Color.White, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (step.done) TextDecoration.LineThrough else null,
                                    color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onMoveStep(selectedTask, step, -1) }, enabled = idx > 0) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Đưa lên", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onMoveStep(selectedTask, step, 1) }, enabled = idx < steps.lastIndex) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Đưa xuống", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteStep(step.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Xóa bước", tint = tokens.dangerText, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
