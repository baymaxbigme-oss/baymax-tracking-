package com.example.ui.modals

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.WrappedPeriodMode
import com.example.model.WrappedStats
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedStoryDialog(
    initialDemo: Boolean,
    getPeriodOptions: (WrappedPeriodMode) -> List<Pair<String, String>>,
    computeStats: (WrappedPeriodMode, String?, Boolean) -> WrappedStats,
    onFireConfetti: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(WrappedPeriodMode.MONTH) }
    var isDemo by remember { mutableStateOf(initialDemo) }
    val options = remember(mode) { getPeriodOptions(mode) }
    var selectedPeriodKey by remember(options) { mutableStateOf(options.firstOrNull()?.first) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var autoPlay by remember { mutableStateOf(true) }
    var periodDropdownExpanded by remember { mutableStateOf(false) }

    val stats = remember(mode, selectedPeriodKey, isDemo) {
        computeStats(mode, selectedPeriodKey, isDemo)
    }

    LaunchedEffect(autoPlay, slideIndex) {
        if (autoPlay) {
            delay(3800)
            if (slideIndex < 3) {
                slideIndex += 1
            } else {
                autoPlay = false
            }
        }
    }

    LaunchedEffect(slideIndex) {
        if (slideIndex == 3) onFireConfetti()
    }

    val summaryText = "✨ Wrapped (${stats.periodLabel})\n🏅 Danh hiệu: ${stats.titleBadge}\n✅ Hoàn thành: ${stats.doneTasks}/${stats.totalTasks} (${stats.completionRate}%)\n⭐ Điểm thưởng: ${stats.pointsEarned}đ\n📌 Nhóm nổi bật: ${stats.topCategoryText}"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF0F172A))
                        )
                    )
                    .padding(18.dp)
            ) {
                // Story Progress Bars
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..3) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            if (i <= slideIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text("✨", fontSize = 20.sp)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Hành Trình Wrapped", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                if (isDemo) {
                                    Surface(shape = CircleShape, color = Color(0xFFFBBF24)) {
                                        Text("DEMO", color = Color(0xFF0F172A), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                    }
                                }
                            }
                            Text("Tổng kết thành tích của bạn", color = Color(0xFFC7D2FE), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        onClick = {
                            isDemo = true
                            slideIndex = 0
                            autoPlay = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFBBF24).copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "▶ Xem Demo",
                            color = Color(0xFFFDE68A),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Color(0xFFC7D2FE))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Mode Switcher
                Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(WrappedPeriodMode.MONTH to "Lịch sử Tháng", WrappedPeriodMode.HALF_YEAR to "Lịch sử 6 Tháng").forEach { (m, lbl) ->
                            val selected = mode == m
                            Surface(
                                onClick = {
                                    mode = m
                                    isDemo = false
                                    slideIndex = 0
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) Color.White else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = lbl,
                                        color = if (selected) Color(0xFF1E1B4B) else Color(0xFFE0E7FF),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = periodDropdownExpanded,
                    onExpandedChange = { periodDropdownExpanded = !periodDropdownExpanded }
                ) {
                    val selectedLabel = options.firstOrNull { it.first == selectedPeriodKey }?.second
                        ?: if (mode == WrappedPeriodMode.MONTH) "Chưa có tháng đã qua (Đang xem Demo)" else "Chưa hết kỳ 6 tháng (Đang xem Demo)"
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = periodDropdownExpanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.5f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = periodDropdownExpanded, onDismissRequest = { periodDropdownExpanded = false }) {
                        if (options.isEmpty()) {
                            DropdownMenuItem(text = { Text("Chưa có kỳ đã qua — Hãy bấm Xem Demo") }, onClick = { periodDropdownExpanded = false })
                        } else {
                            options.forEach { (key, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = {
                                        selectedPeriodKey = key
                                        isDemo = false
                                        slideIndex = 0
                                        periodDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Story Slide Stage
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        when (slideIndex) {
                            0 -> {
                                Text(stats.periodLabel.uppercase(), color = Color(0xFFFCD34D), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(10.dp))
                                Text("🚀", fontSize = 44.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("Nhìn lại chặng đường vừa qua!", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(6.dp))
                                Text("Cùng khám phá những con số ấn tượng, thói quen nổi bật và thành quả bạn đã chinh phục.", color = Color(0xFFE0E7FF), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                            1 -> {
                                Text("NĂNG SUẤT BỨT PHÁ", color = Color(0xFF6EE7B7), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                Text("${stats.doneTasks}/${stats.totalTasks}", color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
                                Text("Đạt ${stats.completionRate}% kế hoạch đề ra", color = Color(0xFF6EE7B7), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((stats.completionRate / 100f).coerceIn(0f, 1f))
                                            .height(12.dp)
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(Color(0xFF34D399), Color(0xFF5EEAD4))))
                                    )
                                }
                            }
                            2 -> {
                                Text("DẤU ẤN NỔI BẬT", color = Color(0xFF7DD3FC), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.12f), modifier = Modifier.weight(1f)) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("Nhóm tâm huyết", color = Color(0xFFC7D2FE), style = MaterialTheme.typography.labelSmall)
                                            Spacer(Modifier.height(4.dp))
                                            Text(stats.topCategoryText, color = Color(0xFF7DD3FC), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.12f), modifier = Modifier.weight(1f)) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("Điểm & Tập trung", color = Color(0xFFC7D2FE), style = MaterialTheme.typography.labelSmall)
                                            Spacer(Modifier.height(4.dp))
                                            Text("${stats.pointsEarned}đ • ${stats.focusSessions} phiên", color = Color(0xFFFCD34D), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Đã hoàn thành bù ${stats.madeUpCount} việc và tự thưởng ${stats.redeemedTotal} phần quà.",
                                    color = Color(0xFFE0E7FF),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                            else -> {
                                Text("DANH HIỆU CỦA BẠN", color = Color(0xFFFCD34D), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF59E0B).copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, Color(0xFFFCD34D).copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stats.titleBadge,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(stats.highlight, color = Color(0xFFE0E7FF), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { slideIndex = (slideIndex - 1).coerceAtLeast(0) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text("← Trước", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                autoPlay = !autoPlay
                                if (autoPlay && slideIndex == 3) slideIndex = 0
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(if (autoPlay) "⏸ Tự chiếu" else "▶ Tự chiếu", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp))
                        }

                        Surface(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, summaryText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ Wrapped"))
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF1E1B4B), modifier = Modifier.size(14.dp))
                                Text("Chia sẻ", color = Color(0xFF1E1B4B), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Button(
                        onClick = { slideIndex = (slideIndex + 1) % 4 },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF0F172A)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tiếp →", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
