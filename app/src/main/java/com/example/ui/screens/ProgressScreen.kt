package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfileBundle
import com.example.model.ChartMode
import com.example.model.TaskCategory
import com.example.ui.components.EmojiOrImageIcon
import com.example.ui.components.GlassCard
import com.example.ui.components.StripedGradientProgressBar
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.PersonalAmber
import com.example.ui.theme.SkyMakeup
import com.example.ui.theme.StudyViolet
import com.example.ui.theme.WorkBlue
import com.example.util.DateUtils
import com.example.viewmodel.DayStats
import com.example.viewmodel.WeekStats

@Composable
fun ProgressSection(
    bundle: ProfileBundle,
    selectedWeek: Int,
    selectedDay: Int,
    chartMode: ChartMode,
    weekStats: WeekStats,
    overallPercent: Int,
    availablePoints: Int,
    streakDays: Int,
    makeupCredits: Int,
    getWeekStats: (Int) -> WeekStats,
    getDayStats: (Int, Int) -> DayStats,
    onChartModeChange: (ChartMode) -> Unit,
    isDesktopWide: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (isDesktopWide) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            ProgressOverviewCard(
                bundle = bundle,
                selectedWeek = selectedWeek,
                weekStats = weekStats,
                overallPercent = overallPercent,
                availablePoints = availablePoints,
                streakDays = streakDays,
                makeupCredits = makeupCredits,
                isWideStats = true,
                modifier = Modifier
                    .weight(7f)
                    .fillMaxHeight()
            )
            ProgressChartCard(
                bundle = bundle,
                selectedWeek = selectedWeek,
                selectedDay = selectedDay,
                chartMode = chartMode,
                getWeekStats = getWeekStats,
                getDayStats = getDayStats,
                onChartModeChange = onChartModeChange,
                modifier = Modifier
                    .weight(5f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ProgressOverviewCard(
                bundle = bundle,
                selectedWeek = selectedWeek,
                weekStats = weekStats,
                overallPercent = overallPercent,
                availablePoints = availablePoints,
                streakDays = streakDays,
                makeupCredits = makeupCredits,
                isWideStats = false,
                modifier = Modifier.fillMaxWidth()
            )
            ProgressChartCard(
                bundle = bundle,
                selectedWeek = selectedWeek,
                selectedDay = selectedDay,
                chartMode = chartMode,
                getWeekStats = getWeekStats,
                getDayStats = getDayStats,
                onChartModeChange = onChartModeChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressOverviewCard(
    bundle: ProfileBundle,
    selectedWeek: Int,
    weekStats: WeekStats,
    overallPercent: Int,
    availablePoints: Int,
    streakDays: Int,
    makeupCredits: Int,
    isWideStats: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val sortedMilestones = bundle.milestones.sortedBy { it.percent }
    val unlockedCount = sortedMilestones.count { weekStats.percent >= it.percent }

    val (badgeText, badgeBg, badgeFg) = when {
        weekStats.total == 0 -> Triple("Chưa có việc", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        weekStats.percent == 100 -> Triple("Hoàn thành tuần!", EmeraldSuccess.copy(alpha = 0.16f), EmeraldSuccess)
        weekStats.percent >= 50 -> Triple("Đang tăng tốc", AmberReward.copy(alpha = 0.18f), Color(0xFF92400E))
        weekStats.percent > 0 -> Triple("Đang tiến triển", tokens.accentSoftBg, tokens.accentText)
        else -> Triple("Sẵn sàng", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    GlassCard(modifier = modifier, contentPadding = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tiến độ Tuần $selectedWeek",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tokens.isDark && weekStats.percent in 50..99) AmberReward else badgeFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "${weekStats.percent}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.accentText,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(Modifier.height(8.dp))

                StripedGradientProgressBar(
                    percent = weekStats.percent,
                    accentPrimary = tokens.accentPrimary
                )

                Spacer(Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "0%",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    sortedMilestones.forEach { m ->
                        val reached = weekStats.percent >= m.percent
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${m.percent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                fontWeight = if (reached) FontWeight.Bold else FontWeight.Medium,
                                color = if (reached) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            EmojiOrImageIcon(
                                emoji = m.emoji,
                                customImagePath = m.customImagePath,
                                modifier = Modifier.size(14.dp),
                                fontSizeSp = 11
                            )
                        }
                    }
                }
            }

            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tiến độ tổng thể lộ trình (${bundle.totalWeeks} tuần)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$overallPercent%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((overallPercent / 100f).coerceIn(0f, 1f))
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(EmeraldSuccess)
                    )
                }
            }

            if (isWideStats) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Việc tuần này", "${weekStats.done}/${weekStats.total}", MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurfaceVariant, tokens.glassSubSurface, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), Modifier.weight(1f))
                    StatTile("Điểm khả dụng", "${availablePoints}đ", AmberReward, Color(0xFFB45309), AmberReward.copy(alpha = 0.12f), AmberReward.copy(alpha = 0.28f), Modifier.weight(1f))
                    StatTile("Thưởng đã mở", "$unlockedCount/${sortedMilestones.size}", EmeraldSuccess, Color(0xFF047857), EmeraldSuccess.copy(alpha = 0.12f), EmeraldSuccess.copy(alpha = 0.28f), Modifier.weight(1f))
                    StatTile("Chuỗi đạt ≥80%", "$streakDays ngày 🔥", Color(0xFFEA580C), Color(0xFFC2410C), Color(0xFFEA580C).copy(alpha = 0.12f), Color(0xFFEA580C).copy(alpha = 0.28f), Modifier.weight(1f))
                    StatTile("Lượt bù", "$makeupCredits 🔄", SkyMakeup, SkyMakeup, SkyMakeup.copy(alpha = 0.12f), SkyMakeup.copy(alpha = 0.35f), Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Việc tuần này", "${weekStats.done}/${weekStats.total}", MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurfaceVariant, tokens.glassSubSurface, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), Modifier.weight(1f))
                        StatTile("Điểm khả dụng", "${availablePoints}đ", AmberReward, Color(0xFFB45309), AmberReward.copy(alpha = 0.12f), AmberReward.copy(alpha = 0.28f), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Thưởng đã mở", "$unlockedCount/${sortedMilestones.size}", EmeraldSuccess, Color(0xFF047857), EmeraldSuccess.copy(alpha = 0.12f), EmeraldSuccess.copy(alpha = 0.28f), Modifier.weight(1f))
                        StatTile("Chuỗi đạt ≥80%", "$streakDays ngày 🔥", Color(0xFFEA580C), Color(0xFFC2410C), Color(0xFFEA580C).copy(alpha = 0.12f), Color(0xFFEA580C).copy(alpha = 0.28f), Modifier.weight(1f))
                    }
                    StatTile("Lượt bù", "$makeupCredits 🔄", SkyMakeup, SkyMakeup, SkyMakeup.copy(alpha = 0.12f), SkyMakeup.copy(alpha = 0.35f), Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ProgressChartCard(
    bundle: ProfileBundle,
    selectedWeek: Int,
    selectedDay: Int,
    chartMode: ChartMode,
    getWeekStats: (Int) -> WeekStats,
    getDayStats: (Int, Int) -> DayStats,
    onChartModeChange: (ChartMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current

    GlassCard(modifier = modifier, contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(17.dp))
                Text(
                    text = when (chartMode) {
                        ChartMode.DAYS -> "Biểu đồ Tuần $selectedWeek (T2 – CN)"
                        ChartMode.WEEKS -> "So sánh tiến độ các tuần"
                        ChartMode.CATEGORIES -> "Phân bổ nhóm việc (Tuần $selectedWeek)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ChartTabPill("7 ngày", chartMode == ChartMode.DAYS, { onChartModeChange(ChartMode.DAYS) }, Modifier.testTag("chart_tab_days"))
                    ChartTabPill("Các tuần", chartMode == ChartMode.WEEKS, { onChartModeChange(ChartMode.WEEKS) }, Modifier.testTag("chart_tab_weeks"))
                    ChartTabPill("Nhóm việc", chartMode == ChartMode.CATEGORIES, { onChartModeChange(ChartMode.CATEGORIES) }, Modifier.testTag("chart_tab_categories"))
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (chartMode) {
            ChartMode.DAYS -> {
                val values = (0..6).map { d -> DateUtils.DAY_LABELS[d] to getDayStats(selectedWeek, d).percent }
                BarChartView(
                    bars = values,
                    highlightedIndex = selectedDay,
                    baseColor = Color(0xFFA5B4FC),
                    highlightColor = Color(0xFF4F46E5)
                )
            }
            ChartMode.WEEKS -> {
                val values = (1..bundle.totalWeeks).map { w -> "Tuần $w" to getWeekStats(w).percent }
                BarChartView(
                    bars = values,
                    highlightedIndex = selectedWeek - 1,
                    baseColor = Color(0xFF6EE7B7),
                    highlightColor = Color(0xFF10B981)
                )
            }
            ChartMode.CATEGORIES -> {
                val counts = TaskCategory.entries.map { cat ->
                    cat to bundle.tasks.count { it.week == selectedWeek && it.category == cat }
                }
                CategoryDonutChart(counts = counts)
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color,
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = if (tokens.isDark) MaterialTheme.colorScheme.onSurfaceVariant else labelColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChartTabPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun BarChartView(
    bars: List<Pair<String, Int>>,
    highlightedIndex: Int,
    baseColor: Color,
    highlightColor: Color
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                listOf(0f, 0.25f, 0.5f, 0.75f).forEach { ratio ->
                    val y = h * ratio
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                if (bars.isNotEmpty()) {
                    val slotW = w / bars.size
                    val barW = (slotW * 0.54f).coerceAtMost(34.dp.toPx())
                    bars.forEachIndexed { idx, (_, pct) ->
                        val barH = (h * (pct / 100f)).coerceAtLeast(if (pct > 0) 4.dp.toPx() else 2.dp.toPx())
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = h - barH
                        drawRoundRect(
                            color = if (idx == highlightedIndex) highlightColor else baseColor,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEachIndexed { idx, (lbl, pct) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == highlightedIndex) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (idx == highlightedIndex) highlightColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(counts: List<Pair<TaskCategory, Int>>) {
    val total = counts.sumOf { it.second }
    val colors = mapOf(
        TaskCategory.WORK to WorkBlue,
        TaskCategory.STUDY to StudyViolet,
        TaskCategory.HEALTH to HealthEmerald,
        TaskCategory.PERSONAL to PersonalAmber
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(136.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val stroke = 20.dp.toPx()
                if (total == 0) {
                    drawArc(
                        color = Color.Gray.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke)
                    )
                } else {
                    var startAngle = -90f
                    counts.forEach { (cat, cnt) ->
                        if (cnt > 0) {
                            val sweep = (cnt.toFloat() / total) * 360f
                            drawArc(
                                color = colors[cat] ?: WorkBlue,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("việc", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            counts.forEach { (cat, cnt) ->
                val c = colors[cat] ?: WorkBlue
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                        Text(cat.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                    Text("$cnt", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
