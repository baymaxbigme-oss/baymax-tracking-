package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfileBundle
import com.example.model.ScheduleTask
import com.example.model.ScheduleViewMode
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatusFilter
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberReward
import com.example.ui.theme.CyanWorkflow
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.PersonalAmber
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SkyMakeup
import com.example.ui.theme.StudyViolet
import com.example.ui.theme.WorkBlue
import com.example.util.DateUtils
import com.example.viewmodel.DayStats
import com.example.viewmodel.WeekStats

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekStripCard(
    bundle: ProfileBundle,
    selectedWeek: Int,
    viewMode: ScheduleViewMode,
    getWeekStats: (Int) -> WeekStats,
    onSelectWeek: (Int) -> Unit,
    onJumpToTodayWeek: () -> Unit,
    onAddWeek: () -> Unit,
    onDuplicateWeek: () -> Unit,
    onOpenTemplates: () -> Unit,
    onChangeViewMode: (ScheduleViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val currentMondayIso = remember { DateUtils.toISODate(DateUtils.getMondayOfDate()) }
    val rawRealWeek = remember(bundle.baseMondayIso, currentMondayIso) {
        DateUtils.rawRealWeekIndex(bundle.baseMondayIso)
    }
    val clampedCurrentWeek = rawRealWeek.coerceIn(1, bundle.totalWeeks.coerceAtLeast(1))
    val pastWeekCount = (clampedCurrentWeek - 1).coerceAtLeast(0)
    var showPastWeeks by remember(bundle.email) { mutableStateOf(false) }

    val visibleWeeks = remember(bundle.totalWeeks, clampedCurrentWeek, selectedWeek, showPastWeeks) {
        (1..bundle.totalWeeks).filter { w ->
            showPastWeeks || w >= clampedCurrentWeek || w == selectedWeek
        }
    }
    val needsJumpToToday = selectedWeek != clampedCurrentWeek || rawRealWeek > bundle.totalWeeks

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Lịch theo tuần",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (pastWeekCount > 0) {
                    Surface(
                        onClick = { showPastWeeks = !showPastWeeks },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showPastWeeks) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (showPastWeeks) tokens.accentPrimary.copy(alpha = 0.35f) else Color.Transparent
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_past_weeks_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = null,
                                tint = if (showPastWeeks) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (showPastWeeks) "Ẩn tuần cũ" else "Lịch sử ($pastWeekCount)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showPastWeeks) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (needsJumpToToday) {
                Surface(
                    onClick = onJumpToTodayWeek,
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("jump_today_week_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, tint = tokens.successText, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (rawRealWeek > bundle.totalWeeks) "Tạo tuần hiện tại" else "Tuần này",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.successText
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(items = visibleWeeks, key = { it }) { weekNum ->
                val active = weekNum == selectedWeek
                val ws = getWeekStats(weekNum)
                val (monStr, sunStr, isCurrentWeek) = remember(bundle.baseMondayIso, weekNum, currentMondayIso) {
                    val m = DateUtils.getDateForWeekDay(bundle.baseMondayIso, weekNum, 0)
                    val s = DateUtils.getDateForWeekDay(bundle.baseMondayIso, weekNum, 6)
                    Triple(
                        DateUtils.formatShortDate(m),
                        DateUtils.formatShortDate(s),
                        DateUtils.toISODate(m) == currentMondayIso
                    )
                }

                Surface(
                    onClick = { onSelectWeek(weekNum) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) tokens.accentPrimary else tokens.glassSubSurface,
                    border = BorderStroke(
                        1.dp,
                        if (active) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("week_tab_$weekNum")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Tuần $weekNum",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) tokens.onAccent else MaterialTheme.colorScheme.onSurface
                            )
                            if (isCurrentWeek) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) tokens.onAccent.copy(alpha = 0.25f) else EmeraldSuccess.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Hiện tại",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) tokens.onAccent else tokens.successText,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (weekNum < clampedCurrentWeek) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) tokens.onAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Cũ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (active) tokens.onAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${ws.percent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "$monStr – $sunStr",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = if (active) tokens.onAccent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onAddWeek,
                shape = RoundedCornerShape(12.dp),
                color = tokens.accentSoftBg,
                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_week_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(15.dp))
                    Text("Thêm tuần", style = MaterialTheme.typography.labelMedium, color = tokens.accentText, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                onClick = onDuplicateWeek,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("duplicate_week_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                    Text("Nhân bản", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                onClick = onOpenTemplates,
                shape = RoundedCornerShape(12.dp),
                color = EmeraldSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.3f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_templates_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = tokens.successText, modifier = Modifier.size(14.dp))
                    Text("Mẫu lịch", style = MaterialTheme.typography.labelMedium, color = tokens.successText, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.weight(1f, fill = false))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    ViewModePill(
                        label = "Ngày",
                        selected = viewMode == ScheduleViewMode.DAY,
                        onClick = { onChangeViewMode(ScheduleViewMode.DAY) },
                        modifier = Modifier.testTag("view_mode_day")
                    )
                    ViewModePill(
                        label = "Lưới",
                        selected = viewMode == ScheduleViewMode.WEEK_GRID,
                        onClick = { onChangeViewMode(ScheduleViewMode.WEEK_GRID) },
                        modifier = Modifier.testTag("view_mode_week")
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewModePill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleSection(
    bundle: ProfileBundle,
    selectedWeek: Int,
    selectedDay: Int,
    viewMode: ScheduleViewMode,
    statusFilter: TaskStatusFilter,
    categoryFilter: TaskCategory?,
    searchQuery: String,
    searchAllWeek: Boolean,
    getDayStats: (Int, Int) -> DayStats,
    isTaskLive: (ScheduleTask) -> Boolean,
    onSelectDay: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchAllWeekChange: (Boolean) -> Unit,
    onCategoryFilterChange: (TaskCategory?) -> Unit,
    onStatusFilterChange: (TaskStatusFilter) -> Unit,
    onToggleTask: (ScheduleTask) -> Unit,
    onOpenWorkflow: (ScheduleTask) -> Unit,
    onOpenFocus: (ScheduleTask) -> Unit,
    onEditTask: (ScheduleTask) -> Unit,
    onDeleteTask: (ScheduleTask) -> Unit,
    onMoveTask: (ScheduleTask, Int) -> Unit,
    onQuickAddForDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val weekDayDates = remember(bundle.baseMondayIso, selectedWeek) {
        (0..6).map { d ->
            val dt = DateUtils.getDateForWeekDay(bundle.baseMondayIso, selectedWeek, d)
            DateUtils.formatShortDate(dt) to DateUtils.isTodayWeekDay(bundle.baseMondayIso, selectedWeek, d)
        }
    }

    GlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        if (viewMode == ScheduleViewMode.DAY) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (dayIdx in 0..6) {
                    val ds = getDayStats(selectedWeek, dayIdx)
                    val active = dayIdx == selectedDay
                    val (dtShort, isToday) = weekDayDates[dayIdx]

                    Surface(
                        onClick = { onSelectDay(dayIdx) },
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            active -> tokens.accentPrimary
                            isToday -> EmeraldSuccess.copy(alpha = 0.14f)
                            else -> tokens.glassSubSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> tokens.accentPrimary
                                isToday -> EmeraldSuccess.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("day_pill_$dayIdx")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = DateUtils.DAY_LABELS[dayIdx],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) tokens.onAccent else MaterialTheme.colorScheme.onSurface
                                )
                                if (isToday) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (active) tokens.onAccent else EmeraldSuccess)
                                    )
                                }
                            }
                            Text(
                                text = dtShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                color = if (active) tokens.onAccent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${ds.done}/${ds.total}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                color = if (active) tokens.onAccent.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(if (active) tokens.onAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((ds.percent / 100f).coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(if (active) tokens.onAccent else EmeraldSuccess)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Search bar + collapsible filter toggle to keep UI airy
        val activeFilterCount = (if (categoryFilter != null) 1 else 0) +
            (if (statusFilter != TaskStatusFilter.ALL) 1 else 0) +
            (if (searchAllWeek) 1 else 0)
        var filtersExpanded by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.glassSubSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Tìm công việc...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(tokens.accentPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSearchChange("") }
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa tìm kiếm", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Surface(
                onClick = { filtersExpanded = !filtersExpanded },
                shape = RoundedCornerShape(14.dp),
                color = if (filtersExpanded || activeFilterCount > 0) tokens.accentSoftBg else tokens.glassSubSurface,
                border = BorderStroke(
                    1.dp,
                    if (filtersExpanded || activeFilterCount > 0) tokens.accentPrimary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_filters_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Bộ lọc",
                        tint = if (filtersExpanded || activeFilterCount > 0) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    if (activeFilterCount > 0) {
                        Surface(shape = CircleShape, color = tokens.accentPrimary) {
                            Text(
                                text = "$activeFilterCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onAccent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = filtersExpanded,
            enter = fadeIn(tween(160)) + expandVertically(tween(200)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlatCategoryButton(
                        label = "Tất cả nhóm",
                        selected = categoryFilter == null,
                        onClick = { onCategoryFilterChange(null) }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FlatCategoryButton(
                            label = cat.label,
                            selected = categoryFilter == cat,
                            onClick = { onCategoryFilterChange(if (categoryFilter == cat) null else cat) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf(
                                TaskStatusFilter.ALL to "Tất cả",
                                TaskStatusFilter.PENDING to "Chưa xong",
                                TaskStatusFilter.DONE to "Đã xong"
                            ).forEach { (filter, label) ->
                                val selected = statusFilter == filter
                                Surface(
                                    onClick = { onStatusFilterChange(filter) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { onSearchAllWeekChange(!searchAllWeek) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (searchAllWeek) tokens.accentSoftBg else tokens.glassSubSurface,
                        border = BorderStroke(
                            1.dp,
                            if (searchAllWeek) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("search_all_week_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Checkbox(
                                checked = searchAllWeek,
                                onCheckedChange = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Cả tuần",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (searchAllWeek) tokens.accentText else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        val weekFilteredTasks = remember(
            bundle.tasks,
            selectedWeek,
            selectedDay,
            statusFilter,
            categoryFilter,
            searchQuery,
            searchAllWeek,
            viewMode
        ) {
            val q = searchQuery.trim().lowercase()
            bundle.tasks.filter { t ->
                if (t.week != selectedWeek) return@filter false
                if (viewMode == ScheduleViewMode.DAY && !searchAllWeek && t.day != selectedDay) return@filter false
                val statusOk = when (statusFilter) {
                    TaskStatusFilter.ALL -> true
                    TaskStatusFilter.DONE -> t.done
                    TaskStatusFilter.PENDING -> !t.done
                }
                val catOk = categoryFilter == null || t.category == categoryFilter
                val qOk = q.isEmpty() || t.title.lowercase().contains(q) || t.category.label.lowercase().contains(q)
                statusOk && catOk && qOk
            }.sortedWith(compareBy<ScheduleTask> { it.day }.thenBy { it.sortOrder }.thenBy { it.start })
        }

        if (viewMode == ScheduleViewMode.WEEK_GRID) {
            val tasksByDay = remember(weekFilteredTasks) { weekFilteredTasks.groupBy { it.day } }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (d in 0..6) {
                    val dayTasks = tasksByDay[d].orEmpty()
                    val ds = getDayStats(selectedWeek, d)
                    val (dtShort, isToday) = weekDayDates[d]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isToday) EmeraldSuccess.copy(alpha = 0.08f) else tokens.glassSubSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isToday) EmeraldSuccess.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = DateUtils.DAY_FULL_NAMES[d],
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$dtShort${if (isToday) " • Hôm nay" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (ds.percent == 100 && ds.total > 0) EmeraldSuccess.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${ds.done}/${ds.total}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ds.percent == 100 && ds.total > 0) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (dayTasks.isEmpty()) {
                                Text(
                                    text = "Trống",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                                )
                            } else {
                                dayTasks.forEach { task ->
                                    key(task.id) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (task.done) EmeraldSuccess.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (task.done) EmeraldSuccess.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .clickable { onEditTask(task) }
                                                .padding(8.dp)
                                        ) {
                                            TaskCheckboxButton(
                                                task = task,
                                                baseMondayIso = bundle.baseMondayIso,
                                                compactSizeDp = 18,
                                                onClick = { onToggleTask(task) }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = task.start,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = tokens.accentText,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        }
                                    }
                                }
                            }
                            Surface(
                                onClick = { onQuickAddForDay(d) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "+ Thêm",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val dayTasks = weekFilteredTasks

            if (dayTasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.glassSubSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 32.dp, horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Ara ara~ Chưa có gì ở đây cả!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${DateUtils.DAY_FULL_NAMES[selectedDay]} (Tuần $selectedWeek) đang trống nè. Nhấn \"Thêm công việc\" để bắt đầu nha~",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    dayTasks.forEach { task ->
                        key(task.id) {
                            TaskCardItem(
                                task = task,
                                baseMondayIso = bundle.baseMondayIso,
                                showDayBadge = searchAllWeek,
                                isLive = isTaskLive(task),
                                onToggle = { onToggleTask(task) },
                                onWorkflow = { onOpenWorkflow(task) },
                                onFocus = { onOpenFocus(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatCategoryButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) tokens.accentSoftBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) tokens.accentPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TaskCheckboxButton(
    task: ScheduleTask,
    baseMondayIso: String,
    compactSizeDp: Int = 24,
    onClick: () -> Unit
) {
    val isToday = DateUtils.isTodayWeekDay(baseMondayIso, task.week, task.day)
    val isPast = DateUtils.isPastWeekDay(baseMondayIso, task.week, task.day)
    val tokens = LocalAppThemeTokens.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(compactSizeDp.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                when {
                    task.done -> EmeraldSuccess
                    isToday -> MaterialTheme.colorScheme.surface
                    isPast -> SkyMakeup.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .border(
                width = 2.dp,
                color = when {
                    task.done -> EmeraldSuccess
                    isToday -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    isPast -> SkyMakeup
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
            .testTag("toggle_task_${task.id}")
    ) {
        when {
            task.done -> Icon(Icons.Default.Check, contentDescription = "Đánh dấu hoàn thành", tint = Color.White, modifier = Modifier.size(15.dp))
            isPast -> Icon(Icons.Default.History, contentDescription = "Việc bỏ lỡ: Dùng Lượt bù", tint = SkyMakeup, modifier = Modifier.size(14.dp))
            !isToday -> Icon(Icons.Default.Lock, contentDescription = "Chưa đến ngày thực tế", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCardItem(
    task: ScheduleTask,
    baseMondayIso: String,
    showDayBadge: Boolean,
    isLive: Boolean,
    onToggle: () -> Unit,
    onWorkflow: () -> Unit,
    onFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    val catColor = when (task.category) {
        TaskCategory.WORK -> tokens.infoText
        TaskCategory.STUDY -> tokens.bonusText
        TaskCategory.HEALTH -> tokens.successText
        TaskCategory.PERSONAL -> tokens.warningText
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            task.done -> EmeraldSuccess.copy(alpha = 0.45f)
            task.priority == TaskPriority.HIGH -> RoseAlert.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        },
        animationSpec = tween(220),
        label = "task_border"
    )
    val cardBg by animateColorAsState(
        targetValue = if (task.done) EmeraldSuccess.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "task_bg"
    )

    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tier 1: Checkbox + Spacious Title + Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskCheckboxButton(task = task, baseMondayIso = baseMondayIso, onClick = onToggle)

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (showDayBadge) append("${DateUtils.DAY_LABELS[task.day]} • ")
                            append("${task.start} – ${task.end}")
                            if (isLive) append(" • Đang diễn ra")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLive) tokens.dangerText else tokens.accentText,
                        fontWeight = if (isLive) FontWeight.Bold else FontWeight.Medium
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("task_menu_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Tùy chọn công việc",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Quy trình các bước") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, tint = tokens.infoText) },
                            onClick = { menuExpanded = false; onWorkflow() }
                        )
                        DropdownMenuItem(
                            text = { Text("Tập trung (Pomodoro)") },
                            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, tint = tokens.warningText) },
                            onClick = { menuExpanded = false; onFocus() }
                        )
                        DropdownMenuItem(
                            text = { Text("Chỉnh sửa") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = tokens.accentText) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Xóa", color = tokens.dangerText) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = tokens.dangerText) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            // Tier 2: Airy, minimal metadata pills
            FlowRow(
                modifier = Modifier.padding(start = 34.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgePill(
                    text = task.category.label,
                    bg = catColor.copy(alpha = 0.14f),
                    fg = catColor,
                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.25f))
                )
                BadgePill(text = "+${task.points}đ", bg = AmberReward.copy(alpha = 0.14f), fg = tokens.warningText)
                if (task.priority == TaskPriority.HIGH) {
                    BadgePill(
                        text = task.priority.badgeText,
                        bg = RoseAlert.copy(alpha = 0.14f),
                        fg = tokens.dangerText
                    )
                }
                if (task.madeUp) {
                    BadgePill(
                        text = "🔄 Đã bù",
                        bg = SkyMakeup.copy(alpha = 0.15f),
                        fg = tokens.infoText
                    )
                }
                if (task.steps.isNotEmpty()) {
                    val doneCount = task.steps.count { it.done }
                    BadgePill(
                        text = "📋 $doneCount/${task.steps.size} bước",
                        bg = CyanWorkflow.copy(alpha = 0.14f),
                        fg = tokens.infoText
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineActionIcon(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BadgePill(
    text: String,
    bg: Color,
    fg: Color,
    border: BorderStroke? = null
) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg, border = border) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
