package com.example.ui.modals

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.model.AmbientType
import com.example.model.SavedPlaylist
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VioletBonus
import com.example.viewmodel.FocusTimerState
import java.util.Locale

private fun formatMMSS(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private sealed class MusicEmbedState {
    data object Empty : MusicEmbedState()
    data object Invalid : MusicEmbedState()
    data class Spotify(val embedUrl: String, val rawUrl: String) : MusicEmbedState()
    data class YouTube(val embedUrl: String, val rawUrl: String) : MusicEmbedState()
}

private fun parseMusicEmbed(rawUrl: String): MusicEmbedState {
    val url = rawUrl.trim()
    if (url.isEmpty()) return MusicEmbedState.Empty

    val spRegex = Regex("""open\.spotify\.com/(?:intl-[a-z-]+/)?(track|album|playlist|episode|artist|show)/([a-zA-Z0-9]+)""")
    val spMatch = spRegex.find(url)
    if (spMatch != null) {
        val type = spMatch.groupValues[1]
        val id = spMatch.groupValues[2]
        return MusicEmbedState.Spotify(
            embedUrl = "https://open.spotify.com/embed/$type/$id?utm_source=generator&theme=0",
            rawUrl = url
        )
    }

    val ytVidRegex = Regex("""(?:v=|youtu\.be/|embed/|shorts/)([a-zA-Z0-9_-]{11})""")
    val ytListRegex = Regex("""[?&]list=([a-zA-Z0-9_-]+)""")
    val ytVidMatch = ytVidRegex.find(url)
    val ytListMatch = ytListRegex.find(url)
    if (ytVidMatch != null || ytListMatch != null) {
        val embedUrl = if (ytVidMatch != null) {
            "https://www.youtube-nocookie.com/embed/${ytVidMatch.groupValues[1]}?rel=0"
        } else {
            "https://www.youtube-nocookie.com/embed/videoseries?list=${ytListMatch!!.groupValues[1]}"
        }
        return MusicEmbedState.YouTube(embedUrl = embedUrl, rawUrl = url)
    }

    return MusicEmbedState.Invalid
}

@Composable
fun FocusTimerDialog(
    focusState: FocusTimerState,
    onDismiss: () -> Unit,
    onSelectPresetMinutes: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onToggleBell: (Boolean) -> Unit,
    onCompleteNow: () -> Unit,
    onJumpToSound: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = tokens.dangerText)
                        Text("Đồng hồ tập trung", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.accentSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = focusState.taskTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(25 to "25 phút", 15 to "15 phút", 5 to "Nghỉ 5p").forEach { (mins, label) ->
                            val selected = focusState.totalSeconds == mins * 60
                            Surface(
                                onClick = { onSelectPresetMinutes(mins) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = formatMMSS(focusState.remainingSeconds),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 52.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onToggleRunning,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoseAlert, contentColor = Color.White),
                        modifier = Modifier.testTag("focus_toggle_button")
                    ) {
                        Text(
                            text = when {
                                focusState.isRunning -> "Tạm dừng"
                                focusState.remainingSeconds < focusState.totalSeconds -> "Tiếp tục"
                                else -> "Bắt đầu"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(onClick = onReset, shape = RoundedCornerShape(12.dp)) {
                        Text("Đặt lại")
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onJumpToSound) {
                        Icon(Icons.Default.Headphones, contentDescription = null, tint = tokens.bonusText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nhạc nền", color = tokens.bonusText, style = MaterialTheme.typography.labelMedium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = focusState.bellEnabled, onCheckedChange = onToggleBell)
                        Text("Chuông báo", style = MaterialTheme.typography.labelMedium)
                    }

                    TextButton(onClick = onCompleteNow) {
                        Text("Xong (+10đ)", color = tokens.successText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SoundStudioDialog(
    ambientPlaying: Boolean,
    ambientType: AmbientType,
    ambientVolume: Int,
    ambientTone: Int,
    savedPlaylists: List<SavedPlaylist>,
    onDismiss: () -> Unit,
    onToggleAmbient: () -> Unit,
    onSelectType: (AmbientType) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToneChange: (Int) -> Unit,
    onSavePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onInvalidUrl: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAppThemeTokens.current
    var activeTab by remember { mutableIntStateOf(0) }
    var typeExpanded by remember { mutableStateOf(false) }
    var linkInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var activeEmbed by remember { mutableStateOf<MusicEmbedState>(MusicEmbedState.Empty) }

    fun openExternalUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            onInvalidUrl()
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clean)))
        } catch (_: Exception) {
            onInvalidUrl()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Headphones, contentDescription = null, tint = tokens.bonusText)
                        Text("Nhạc & Âm thanh tập trung", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(0 to "Âm thanh nền tùy chỉnh", 1 to "Spotify & YouTube Music").forEach { (idx, lbl) ->
                            Surface(
                                onClick = { activeTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (activeTab == idx) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (activeTab == 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = typeExpanded,
                                    onExpandedChange = { typeExpanded = !typeExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = ambientType.label,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                                        AmbientType.entries.forEach { t ->
                                            DropdownMenuItem(
                                                text = { Text(t.label) },
                                                onClick = {
                                                    onSelectType(t)
                                                    typeExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = onToggleAmbient,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (ambientPlaying) Color(0xFF047857) else VioletBonus,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("ambient_toggle_button")
                                ) {
                                    Text(if (ambientPlaying) "Tắt âm" else "Bật âm", fontWeight = FontWeight.Bold)
                                }
                            }

                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Âm lượng", style = MaterialTheme.typography.labelMedium)
                                    Text("$ambientVolume%", style = MaterialTheme.typography.labelMedium, color = tokens.bonusText, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = ambientVolume.toFloat(),
                                    onValueChange = { onVolumeChange(it.toInt()) },
                                    valueRange = 0f..100f
                                )
                            }

                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Độ trầm / ấm", style = MaterialTheme.typography.labelMedium)
                                    Text("$ambientTone%", style = MaterialTheme.typography.labelMedium, color = tokens.bonusText, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = ambientTone.toFloat(),
                                    onValueChange = { onToneChange(it.toInt()) },
                                    valueRange = 10f..100f
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = linkInput,
                                    onValueChange = { linkInput = it },
                                    placeholder = { Text("Dán link Spotify hoặc YouTube / YT Music...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { activeEmbed = parseMusicEmbed(linkInput) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletBonus, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("music_embed_play_button")
                                ) {
                                    Text("Phát", fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    placeholder = { Text("Đặt tên để lưu vào danh sách (tùy chọn)...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = {
                                        onSavePlaylist(nameInput, linkInput)
                                        if (linkInput.isNotBlank()) {
                                            activeEmbed = parseMusicEmbed(linkInput)
                                            nameInput = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Lưu link",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Danh sách phát nhanh:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedPlaylists.forEach { pl ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = VioletBonus.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, VioletBonus.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Text(
                                        text = "🎵 ${pl.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.bonusText,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                linkInput = pl.url
                                                activeEmbed = parseMusicEmbed(pl.url)
                                            }
                                            .padding(vertical = 4.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { onDeletePlaylist(pl.id) }
                                    ) {
                                        Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Embed Player Container matching #musicEmbedContainer
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 152.dp)
                    ) {
                        when (val embed = activeEmbed) {
                            MusicEmbedState.Empty -> {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(152.dp).padding(12.dp)) {
                                    Text(
                                        text = "Chọn một danh sách phát nhanh hoặc dán link Spotify / YouTube Music ở trên.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            MusicEmbedState.Invalid -> {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(152.dp).padding(12.dp)) {
                                    Text(
                                        text = "Link chưa đúng định dạng Spotify hoặc YouTube / YT Music. Hãy copy nguyên URL từ thanh địa chỉ hoặc nút Chia sẻ.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.dangerText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            is MusicEmbedState.Spotify -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    MusicEmbedWebView(
                                        embedUrl = embed.embedUrl,
                                        heightDp = 152,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Nếu Spotify chỉ phát 30s, hãy đăng nhập Spotify trên trình duyệt hoặc mở tab ngoài.",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Mở tab ngoài",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.successText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { openExternalUrl(embed.rawUrl) }
                                                .padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                            is MusicEmbedState.YouTube -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    MusicEmbedWebView(
                                        embedUrl = embed.embedUrl,
                                        heightDp = 180,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Một số bài nhạc bản quyền chặn nhúng, bấm mở tab ngoài nếu không phát được.",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Mở YT Music",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.dangerText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { openExternalUrl(embed.rawUrl) }
                                                .padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { openExternalUrl("https://open.spotify.com") },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1DB954).copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text("Mở Spotify", color = tokens.successText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = tokens.successText, modifier = Modifier.size(14.dp))
                            }
                        }
                        Surface(
                            onClick = { openExternalUrl("https://music.youtube.com") },
                            shape = RoundedCornerShape(12.dp),
                            color = RoseAlert.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text("Mở YT Music", color = tokens.dangerText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = tokens.dangerText, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MusicEmbedWebView(
    embedUrl: String,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                loadUrl(embedUrl)
                webViewRef = this
            }
        },
        update = { wv ->
            if (wv.url != embedUrl) {
                wv.loadUrl(embedUrl)
            }
        },
        modifier = modifier.height(heightDp.dp)
    )
}

@Composable
fun MiniFloatingControlBar(
    focusState: FocusTimerState,
    ambientPlaying: Boolean,
    onOpenFocus: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleAmbient: () -> Unit,
    onOpenSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = focusState.isRunning || focusState.remainingSeconds < focusState.totalSeconds || ambientPlaying
    if (!visible) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF20F172A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shadowElevation = 10.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Surface(
                onClick = onOpenFocus,
                color = Color.Transparent,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
                    Text(
                        text = formatMMSS(focusState.remainingSeconds),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Surface(
                onClick = onToggleFocus,
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = if (focusState.isRunning) "⏸" else "▶",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }

            Surface(
                onClick = onToggleAmbient,
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.Headphones, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(14.dp))
                    Text(
                        text = if (ambientPlaying) "Đang bật" else "Tắt",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            IconButton(onClick = onOpenSound) {
                Icon(Icons.Default.Settings, contentDescription = "Mở Nhạc & Âm thanh", tint = Color(0xFFCBD5E1), modifier = Modifier.size(16.dp))
            }
        }
    }
}
