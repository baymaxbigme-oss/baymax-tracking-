package com.example.ui.modals

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.ColorUtils
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BackupSyncManager
import com.example.data.ProfileBundle
import com.example.data.ShortcutBindings
import com.example.model.SurfaceMode
import com.example.model.ThemePreset
import com.example.model.ThemeSettings
import com.example.ui.components.CircularColorWheelPicker
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.presetGradientColors
import com.example.viewmodel.PendingWallpaperPrompt
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private val APP_ICONS = listOf("📅", "🚀", "✨", "🎯", "🌿", "⚡", "📘", "🏆")
private val ACCENT_SWATCHES = listOf(0xFF4F46E5L, 0xFF059669L, 0xFFEA580CL, 0xFFE11D48L, 0xFF0284C7L, 0xFF7C3AEDL)
private val BG_COLOR_SWATCHES = listOf(0xFFEEF2FFL, 0xFFFDF2F8L, 0xFFECFDF5L, 0xFFFFF7EDL, 0xFF0F172AL, 0xFF1E1B4BL, 0xFF134E4AL, 0xFF18181BL)
private val CARD_COLOR_SWATCHES = listOf(0xFFFFFFFFL, 0xFFF8FAFCL, 0xFFFFF1F2L, 0xFFF0FDF4L, 0xFF0F172AL, 0xFF1E293BL, 0xFF1E1B4BL, 0xFF27272AL)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeCustomizationDialog(
    activeEmail: String,
    themeSettings: ThemeSettings,
    onSelectPreset: (ThemePreset) -> Unit,
    onPickWallpaper: (Uri) -> Unit,
    onPickAppIcon: (Uri) -> Unit,
    onPreviewTheme: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onUpdateTheme: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onResetTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickWallpaper(uri)
    }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickAppIcon(uri)
    }

    // 0 = Background, 1 = Components (Accent + Card Surface), 2 = Header Icon
    var activeSectionTab by remember { mutableIntStateOf(0) }
    // 0 = Accent color, 1 = Card surface color
    var componentTargetTab by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = tokens.accentText)
                            Text("Tùy chỉnh Giao diện", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Lưu riêng cho: ${activeEmail.ifBlank { "Chế độ Khách" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng")
                    }
                }

                // Live Mini Preview Card
                ThemeMiniPreviewCard(themeSettings = themeSettings)

                // Segmented Section Tabs
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeDialogTabChip(
                            icon = Icons.Default.Wallpaper,
                            label = "Màu nền",
                            selected = activeSectionTab == 0,
                            onClick = { activeSectionTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeDialogTabChip(
                            icon = Icons.Default.Tune,
                            label = "Thành phần",
                            selected = activeSectionTab == 1,
                            onClick = { activeSectionTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeDialogTabChip(
                            icon = Icons.Default.AutoAwesome,
                            label = "Biểu tượng",
                            selected = activeSectionTab == 2,
                            onClick = { activeSectionTab = 2 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (activeSectionTab) {
                    0 -> {
                        // TAB 0: BACKGROUND COLOR WHEEL + PRESETS + WALLPAPER
                        Text("Mẫu nền nhanh", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreset.entries.forEach { preset ->
                                val active = !themeSettings.useBundledWallpaper &&
                                    themeSettings.customImagePath.isBlank() &&
                                    themeSettings.customBgColorHex == null &&
                                    themeSettings.preset == preset
                                Surface(
                                    onClick = { onSelectPreset(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        if (active) 2.5.dp else 1.2.dp,
                                        if (active) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Box(modifier = Modifier.background(Brush.linearGradient(presetGradientColors(preset))))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.accentSoftBg,
                                border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_wallpaper_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Chọn ảnh nền",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.accentText,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!themeSettings.useBundledWallpaper || themeSettings.customImagePath.isNotBlank() || themeSettings.customBgColorHex != null) {
                                Surface(
                                    onClick = {
                                        onUpdateTheme {
                                            it.copy(
                                                customImagePath = "",
                                                useBundledWallpaper = true,
                                                customBgColorHex = null,
                                                autoDarkFromImage = false
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = "Ảnh mặc định",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bảng tròn màu nền tùy chỉnh", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            if (themeSettings.customBgColorHex != null) {
                                Text(
                                    text = "Đang dùng màu tùy chỉnh",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        val activeBgHex = themeSettings.customBgColorHex ?: when (themeSettings.preset) {
                            ThemePreset.CLEAN -> 0xFFF8FAFCL
                            ThemePreset.AURORA -> 0xFFEEF2FFL
                            ThemePreset.SUNSET -> 0xFFFFEDD5L
                            ThemePreset.FOREST -> 0xFFD1FAE5L
                            ThemePreset.MIDNIGHT -> 0xFF0F172AL
                        }

                        CircularColorWheelPicker(
                            selectedColorHex = activeBgHex,
                            quickSwatches = BG_COLOR_SWATCHES,
                            onColorChange = { hex ->
                                onPreviewTheme {
                                    it.copy(
                                        customBgColorHex = hex,
                                        customImagePath = "",
                                        useBundledWallpaper = false,
                                        autoDarkFromImage = false
                                    )
                                }
                            },
                            onColorCommit = { hex ->
                                onUpdateTheme {
                                    it.copy(
                                        customBgColorHex = hex,
                                        customImagePath = "",
                                        useBundledWallpaper = false,
                                        autoDarkFromImage = false
                                    )
                                }
                            },
                            wheelSize = 180.dp
                        )

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Độ dịu / Làm mờ nền", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${themeSettings.overlayPercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = tokens.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Slider(
                                value = themeSettings.overlayPercent.toFloat(),
                                onValueChange = { v -> onPreviewTheme { it.copy(overlayPercent = v.toInt()) } },
                                onValueChangeFinished = { onUpdateTheme { it } },
                                valueRange = 0f..70f
                            )
                        }
                    }

                    1 -> {
                        // TAB 1: COMPONENT COLORS (ACCENT + CARD SURFACE) & SHAPE
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = { componentTargetTab = 0 },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (componentTargetTab == 0) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Màu nhấn & Nút",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (componentTargetTab == 0) FontWeight.Bold else FontWeight.Medium,
                                        color = if (componentTargetTab == 0) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = { componentTargetTab = 1 },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (componentTargetTab == 1) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = "Màu khung thẻ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (componentTargetTab == 1) FontWeight.Bold else FontWeight.Medium,
                                        color = if (componentTargetTab == 1) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }

                        if (componentTargetTab == 0) {
                            val activeAccentHex = themeSettings.accentColorHex ?: themeSettings.preset.defaultAccentHex
                            CircularColorWheelPicker(
                                selectedColorHex = activeAccentHex,
                                quickSwatches = ACCENT_SWATCHES,
                                onColorChange = { hex -> onPreviewTheme { it.copy(accentColorHex = hex) } },
                                onColorCommit = { hex -> onUpdateTheme { it.copy(accentColorHex = hex) } },
                                wheelSize = 180.dp
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Chọn màu nền cho các thẻ thành phần", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (themeSettings.customCardColorHex != null) {
                                    TextButton(
                                        onClick = { onUpdateTheme { it.copy(customCardColorHex = null) } },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Về tự động", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            val activeCardHex = themeSettings.customCardColorHex ?: if (tokens.isDark) 0xFF0F172AL else 0xFFFFFFFFL
                            CircularColorWheelPicker(
                                selectedColorHex = activeCardHex,
                                quickSwatches = CARD_COLOR_SWATCHES,
                                onColorChange = { hex -> onPreviewTheme { it.copy(customCardColorHex = hex) } },
                                onColorCommit = { hex -> onUpdateTheme { it.copy(customCardColorHex = hex) } },
                                wheelSize = 180.dp
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chế độ sáng / tối", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)) {
                                Row(modifier = Modifier.padding(2.dp)) {
                                    listOf(
                                        SurfaceMode.AUTO to "Tự động",
                                        SurfaceMode.LIGHT to "☀️ Sáng",
                                        SurfaceMode.DARK to "🌙 Tối"
                                    ).forEach { (sm, lbl) ->
                                        val selected = themeSettings.surfaceMode == sm
                                        Surface(
                                            onClick = { onUpdateTheme { it.copy(surfaceMode = sm) } },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Độ đục thẻ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${themeSettings.cardOpacityPercent}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = tokens.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = themeSettings.cardOpacityPercent.toFloat(),
                                    onValueChange = { v -> onPreviewTheme { it.copy(cardOpacityPercent = v.toInt()) } },
                                    onValueChangeFinished = { onUpdateTheme { it } },
                                    valueRange = 45f..98f
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Bo góc thẻ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${themeSettings.cardRadiusDp}dp",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = tokens.accentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = themeSettings.cardRadiusDp.toFloat(),
                                    onValueChange = { v -> onPreviewTheme { it.copy(cardRadiusDp = v.toInt()) } },
                                    onValueChangeFinished = { onUpdateTheme { it } },
                                    valueRange = 6f..28f
                                )
                            }
                        }
                    }

                    else -> {
                        // TAB 2: HEADER APP ICON
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Biểu tượng đầu trang", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!themeSettings.useBundledAppIcon || themeSettings.appIconImagePath.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            onUpdateTheme {
                                                it.copy(appIconImagePath = "", useBundledAppIcon = true, appIconEmoji = "📅")
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = "Mặc định",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.accentSoftBg,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Upload, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(13.dp))
                                        Text("Tải ảnh", style = MaterialTheme.typography.labelSmall, color = tokens.accentText, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = themeSettings.appIconEmoji,
                                onValueChange = { v ->
                                    onUpdateTheme { it.copy(appIconEmoji = v.take(8), appIconImagePath = "", useBundledAppIcon = false) }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.width(62.dp)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                APP_ICONS.forEach { ic ->
                                    val selected = !themeSettings.useBundledAppIcon &&
                                        themeSettings.appIconImagePath.isBlank() &&
                                        themeSettings.appIconEmoji == ic
                                    Surface(
                                        onClick = { onUpdateTheme { it.copy(appIconEmoji = ic, appIconImagePath = "", useBundledAppIcon = false) } },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) tokens.accentPrimary else Color.Transparent
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Text(ic, fontSize = 18.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onResetTheme) {
                        Text("Khôi phục mặc định", color = tokens.dangerText, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Xong", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun ThemeDialogTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(180),
        label = "theme_tab_bg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ThemeMiniPreviewCard(themeSettings: ThemeSettings) {
    val tokens = LocalAppThemeTokens.current
    val hasCustomImg = remember(themeSettings.customImagePath) {
        themeSettings.customImagePath.isNotBlank() && File(themeSettings.customImagePath).exists()
    }
    val hasBundledImg = !hasCustomImg && themeSettings.useBundledWallpaper

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
    ) {
        when {
            hasCustomImg -> {
                AsyncImage(
                    model = remember(themeSettings.customImagePath) { File(themeSettings.customImagePath) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            hasBundledImg -> {
                Image(
                    painter = painterResource(id = R.drawable.default_app_wallpaper),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            themeSettings.customBgColorHex != null -> {
                val baseArgb = themeSettings.customBgColorHex.toInt()
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(baseArgb, hsl)
                val endHsl = floatArrayOf(
                    (hsl[0] + 18f) % 360f,
                    (hsl[1] * 0.92f).coerceIn(0f, 1f),
                    (hsl[2] + if (hsl[2] > 0.55f) -0.09f else 0.09f).coerceIn(0.05f, 0.96f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(baseArgb), Color(ColorUtils.HSLToColor(endHsl)))))
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(presetGradientColors(themeSettings.preset)))
                )
            }
        }

        val overlayAlpha = (themeSettings.overlayPercent / 100f).let {
            if (hasCustomImg || hasBundledImg) it.coerceAtLeast(0.18f) else it
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background((if (tokens.isBackdropDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)).copy(alpha = overlayAlpha * 0.72f))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(tokens.cardRadius.coerceAtMost(20.dp)),
                color = tokens.glassSurface,
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Xem trước giao diện",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentPrimary)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.accentPrimary
                    ) {
                        Text(
                            text = "Nút mẫu",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OptimizeWallpaperDialog(
    pending: PendingWallpaperPrompt,
    onKeepOriginal: () -> Unit,
    onOptimizeAndSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    val sizeBytes = pending.inspection.sizeBytes
    val sizeText = if (sizeBytes >= 1024L * 1024L) {
        String.format(Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
    } else {
        "${(sizeBytes / 1024L).coerceAtLeast(1)} KB"
    }
    val dimsText = if (pending.inspection.width > 0 && pending.inspection.height > 0) {
        "${pending.inspection.width}×${pending.inspection.height}px"
    } else {
        "độ phân giải cao"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = tokens.accentSoftBg, modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(20.dp))
                        }
                    }
                    Text("Tối ưu dung lượng ảnh nền?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "Ảnh bạn chọn có kích thước $sizeText ($dimsText). Thu gọn về tối đa 1920px sẽ giúp lưu ổn định và mượt hơn trên thiết bị.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onKeepOriginal, modifier = Modifier.testTag("keep_original_img_button")) {
                        Text("Giữ nguyên ảnh gốc", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = onOptimizeAndSave,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("optimize_save_img_button")
                    ) {
                        Text("Tối ưu & Lưu", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class ShortcutDefinition(
    val actionKey: String,
    val label: String,
    val currentKey: String
)

private fun formatShortcutDisplay(keyStr: String): String = when (keyStr) {
    " " -> "Space"
    "" -> "?"
    else -> keyStr.uppercase()
}

private fun extractShortcutCharFromKeyEvent(key: Key): String? = when (key) {
    Key.Spacebar -> " "
    Key.Slash -> "/"
    Key.A -> "a"; Key.B -> "b"; Key.C -> "c"; Key.D -> "d"; Key.E -> "e"
    Key.F -> "f"; Key.G -> "g"; Key.H -> "h"; Key.I -> "i"; Key.J -> "j"
    Key.K -> "k"; Key.L -> "l"; Key.M -> "m"; Key.N -> "n"; Key.O -> "o"
    Key.P -> "p"; Key.Q -> "q"; Key.R -> "r"; Key.S -> "s"; Key.T -> "t"
    Key.U -> "u"; Key.V -> "v"; Key.W -> "w"; Key.X -> "x"; Key.Y -> "y"
    Key.Z -> "z"
    Key.Zero -> "0"; Key.One -> "1"; Key.Two -> "2"; Key.Three -> "3"; Key.Four -> "4"
    Key.Five -> "5"; Key.Six -> "6"; Key.Seven -> "7"; Key.Eight -> "8"; Key.Nine -> "9"
    else -> null
}

@Composable
fun ShortcutsDialog(
    enabled: Boolean,
    bindings: ShortcutBindings,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateBinding: (String, String) -> Unit,
    onResetShortcuts: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    var capturingActionKey by remember { mutableStateOf<String?>(null) }

    val items = listOf(
        ShortcutDefinition("newTask", "Thêm công việc mới", bindings.newTask),
        ShortcutDefinition("search", "Tìm kiếm nhanh", bindings.search),
        ShortcutDefinition("focusTimer", "Mở đồng hồ tập trung", bindings.focusTimer),
        ShortcutDefinition("soundModal", "Mở Nhạc & Âm thanh", bindings.soundModal),
        ShortcutDefinition("toggleView", "Chuyển Theo ngày / Lưới cả tuần", bindings.toggleView),
        ShortcutDefinition("themeModal", "Mở Tùy chỉnh giao diện", bindings.themeModal),
        ShortcutDefinition("pauseTimer", "Tạm dừng / Tiếp tục đồng hồ", bindings.pauseTimer)
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { ev ->
                    val target = capturingActionKey
                    if (target != null && ev.type == KeyEventType.KeyDown) {
                        if (ev.key == Key.Escape) {
                            capturingActionKey = null
                            return@onPreviewKeyEvent true
                        }
                        val ch = extractShortcutCharFromKeyEvent(ev.key)
                        if (ch != null) {
                            onUpdateBinding(target, ch)
                            capturingActionKey = null
                            return@onPreviewKeyEvent true
                        }
                    }
                    false
                }
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = tokens.accentText)
                        Text("Phím tắt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }

                Surface(
                    onClick = { onToggleEnabled(!enabled) },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.glassSubSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kích hoạt phím tắt nhanh", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Checkbox(checked = enabled, onCheckedChange = onToggleEnabled)
                    }
                }

                Text(
                    text = "Bấm nút Đổi phím rồi nhấn phím trên bàn phím (hoặc nhập 1 ký tự) để gán lại chức năng. Nhấn Esc để đóng nhanh.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    items.forEach { def ->
                        val isCapturing = capturingActionKey == def.actionKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCapturing) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (isCapturing) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = def.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = formatShortcutDisplay(def.currentKey),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    onClick = { capturingActionKey = if (isCapturing) null else def.actionKey },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCapturing) tokens.accentPrimary else tokens.accentSoftBg,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = if (isCapturing) "Nhấn phím..." else "Đổi phím",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCapturing) tokens.onAccent else tokens.accentText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (capturingActionKey != null) {
                    val activeDef = items.firstOrNull { it.actionKey == capturingActionKey }
                    var manualChar by remember(capturingActionKey) { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualChar,
                            onValueChange = { raw ->
                                val c = raw.takeLast(1).lowercase()
                                if (c.isNotEmpty() && capturingActionKey != null) {
                                    onUpdateBinding(capturingActionKey!!, c)
                                    capturingActionKey = null
                                }
                            },
                            label = { Text("Gõ phím cho: ${activeDef?.label ?: ""}") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            capturingActionKey?.let { onUpdateBinding(it, " ") }
                            capturingActionKey = null
                        }) { Text("Space") }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onResetShortcuts) {
                        Text("Khôi phục mặc định", color = tokens.dangerText, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Xong", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun ToolsBackupDialog(
    selectedWeek: Int,
    onExportIcsText: () -> String?,
    onExportJsonText: () -> String?,
    onImportJsonText: (String) -> Unit,
    onShowMessage: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAppThemeTokens.current

    val icsCreator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri != null) {
            val content = onExportIcsText()
            if (content != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    onShowMessage("Yattaaa! Thành công rồi!", "Đã xuất lịch Tuần $selectedWeek (.ics) để nhập vào Google Calendar nè~", false)
                } catch (_: Exception) {
                    onShowMessage("Naniii?! Có lỗi xảy ra rồi!", "Mouu~ Không thể lưu file .ics mất rồi...", true)
                }
            }
        }
    }

    val jsonCreator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val content = onExportJsonText()
            if (content != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                    onShowMessage("Yattaaa! Thành công rồi!", "File JSON sao lưu đã được lưu an toàn rồi nè~", false)
                } catch (_: Exception) {
                    onShowMessage("Naniii?! Có lỗi xảy ra rồi!", "Mouu~ Không thể lưu file JSON mất rồi...", true)
                }
            }
        }
    }

    val jsonOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (text.isNotBlank()) {
                    onImportJsonText(text)
                    onDismiss()
                }
            } catch (_: Exception) {
                onShowMessage("Oopsie~ Thử lại một lần nữa nhé!", "Gomenasai~ File này không phải sao lưu JSON hợp lệ rồi.", true)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = tokens.successText)
                        Text("Xuất lịch & Sao lưu dữ liệu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }

                Surface(shape = RoundedCornerShape(14.dp), color = EmeraldSuccess.copy(alpha = 0.1f), border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Xuất lịch tuần sang Google / Apple Calendar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Tải file .ics cho Tuần $selectedWeek để nhập trực tiếp vào ứng dụng lịch của bạn.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = { icsCreator.launch("lich-tuan-$selectedWeek.ics") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Tải file lịch (.ics)", fontWeight = FontWeight.Bold) }
                    }
                }

                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sao lưu & Khôi phục toàn bộ dữ liệu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Lưu toàn bộ lịch trình, mốc thưởng và giao diện thành file JSON để chuyển sang thiết bị khác.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { jsonCreator.launch("thoigianbieu-saoluu.json") },
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Xuất file sao lưu", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            OutlinedButton(
                                onClick = { jsonOpener.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Nhập từ file", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountProfileDialog(
    bundle: ProfileBundle,
    activeEmail: String,
    savedEmails: List<String>,
    onSwitchAccount: (String, Boolean, String) -> Unit,
    onLogoutToGuest: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onEnableSecurity: (String, Boolean) -> Unit,
    onUpdateLockOnLoad: (Boolean) -> Unit,
    onVerifyCurrentSecret: (String) -> Boolean,
    onDisableSecurity: () -> Unit,
    onBuildSyncPackage: (String?) -> String?,
    onImportSyncPackage: (String, String?) -> Boolean,
    onShowMessage: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalAppThemeTokens.current
    var activeTab by remember { mutableIntStateOf(0) }
    var emailInput by remember { mutableStateOf("") }
    var passInput by remember { mutableStateOf("") }
    var carryOver by remember { mutableStateOf(false) }

    var newPinInput by remember { mutableStateOf("") }
    var lockOnLoadNew by remember { mutableStateOf(false) }

    var pasteSyncVisible by remember { mutableStateOf(false) }
    var pasteSyncText by remember { mutableStateOf("") }

    var pendingPinAction by remember { mutableStateOf<String?>(null) }
    var pendingSyncPayload by remember { mutableStateOf("") }

    val syncCreator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingSyncPayload.isNotBlank()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingSyncPayload.toByteArray(Charsets.UTF_8)) }
                onShowMessage("Yattaaa! Thành công rồi!", "Đã xuất file .tgbsync để gửi sang thiết bị khác rồi nè~", false)
            } catch (_: Exception) {
                onShowMessage("Naniii?! Có lỗi xảy ra rồi!", "Mouu~ Không thể lưu file .tgbsync mất rồi...", true)
            }
            pendingSyncPayload = ""
        }
    }

    val syncOpener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (text.isNotBlank()) {
                    val encrypted = BackupSyncManager.isSyncPackageEncrypted(text)
                    if (encrypted) {
                        pendingSyncPayload = text
                        pendingPinAction = "import_sync"
                    } else {
                        if (onImportSyncPackage(text, null)) onDismiss()
                        else onShowMessage("Ehhh?! Hình như có gì đó sai sai...", "Gomenasai~ Gói đồng bộ này không hợp lệ rồi.", true)
                    }
                }
            } catch (_: Exception) {
                onShowMessage("Oopsie~ Thử lại một lần nữa nhé!", "Tệp đồng bộ không đúng định dạng rồi nè~", true)
            }
        }
    }

    if (pendingPinAction != null) {
        SecurityPinDialog(
            title = when (pendingPinAction) {
                "change" -> "Xác nhận mật khẩu hiện tại"
                "remove" -> "Xác nhận gỡ mật khẩu"
                "export_file", "export_copy" -> "Mã hóa gói đồng bộ"
                else -> "Giải mã gói đồng bộ"
            },
            subtitle = activeEmail.ifBlank { "Hồ sơ đồng bộ" },
            allowCancel = true,
            cancelLabel = "Hủy",
            onDismiss = { pendingPinAction = null },
            onSubmit = { pin ->
                when (pendingPinAction) {
                    "change", "remove" -> {
                        if (!onVerifyCurrentSecret(pin)) false
                        else {
                            onDisableSecurity()
                            pendingPinAction = null
                            true
                        }
                    }
                    "export_file" -> {
                        if (!onVerifyCurrentSecret(pin)) false
                        else {
                            val pkg = onBuildSyncPackage(pin)
                            if (pkg != null) {
                                pendingSyncPayload = pkg
                                val safeName = activeEmail.ifBlank { "khach" }.replace(Regex("[^a-zA-Z0-9@._-]"), "_")
                                syncCreator.launch("dong-bo-$safeName.tgbsync")
                            }
                            pendingPinAction = null
                            true
                        }
                    }
                    "export_copy" -> {
                        if (!onVerifyCurrentSecret(pin)) false
                        else {
                            val pkg = onBuildSyncPackage(pin)
                            if (pkg != null) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("TGBSYNC", pkg))
                                onShowMessage("Yattaaa! Thành công rồi!", "Đã copy mã đồng bộ! Dán ở thiết bị kia để khôi phục nha~", false)
                            }
                            pendingPinAction = null
                            true
                        }
                    }
                    "import_sync" -> {
                        val ok = onImportSyncPackage(pendingSyncPayload, pin)
                        if (ok) {
                            pendingPinAction = null
                            onDismiss()
                        }
                        ok
                    }
                    else -> false
                }
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = tokens.accentText)
                        Text("Tài khoản theo Email", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                }

                Surface(shape = RoundedCornerShape(14.dp), color = tokens.accentSoftBg, border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.3f))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ĐANG SỬ DỤNG", style = MaterialTheme.typography.labelSmall, color = tokens.accentText, fontWeight = FontWeight.Bold)
                            Text(activeEmail.ifBlank { "Chế độ Khách (Mặc định)" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (activeEmail.isNotBlank()) {
                            OutlinedButton(onClick = { onLogoutToGuest(); onDismiss() }, shape = RoundedCornerShape(10.dp)) {
                                Text("Đăng xuất", color = tokens.dangerText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(0 to "👤 Hồ sơ & Bảo mật", 1 to "☁️ Đồng bộ (Cloud/File)").forEach { (idx, lbl) ->
                            Surface(
                                onClick = { activeTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (activeTab == idx) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Đăng nhập hoặc tạo hồ sơ bằng Email") },
                        placeholder = { Text("ví dụ: minh.nguyen@gmail.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passInput,
                        onValueChange = { passInput = it },
                        label = { Text("Mật khẩu tài khoản (nếu đã khóa)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = carryOver, onCheckedChange = { carryOver = it })
                        Text("Mang theo lịch trình & giao diện hiện tại vào tài khoản mới", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            if (emailInput.isNotBlank()) {
                                onSwitchAccount(emailInput, carryOver, passInput)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Đăng nhập / Tạo hồ sơ", fontWeight = FontWeight.Bold) }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = tokens.successText, modifier = Modifier.size(18.dp))
                            Text("Bảo mật tài khoản", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = CircleShape, color = if (bundle.security.enabled) EmeraldSuccess.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = if (bundle.security.enabled) "Đã bật 🔐" else "Chưa đặt mật khẩu",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bundle.security.enabled) tokens.successText else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (!bundle.security.enabled) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { newPinInput = it },
                                label = { Text("Nhập mật khẩu / PIN mới...") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onEnableSecurity(newPinInput, lockOnLoadNew)
                                    newPinInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857), contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Lưu khóa", fontWeight = FontWeight.Bold) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = lockOnLoadNew, onCheckedChange = { lockOnLoadNew = it })
                            Text("Yêu cầu mật khẩu mỗi khi mở lại ứng dụng", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = bundle.security.lockOnLoad, onCheckedChange = onUpdateLockOnLoad)
                            Text("Yêu cầu mật khẩu mỗi khi mở lại ứng dụng", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pendingPinAction = "change" }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Text("Đổi mật khẩu", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(onClick = { pendingPinAction = "remove" }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Text("Gỡ khóa bảo mật", color = tokens.dangerText, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (savedEmails.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text("Các tài khoản đã lưu trên máy:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        savedEmails.forEach { email ->
                            val isCurrent = email == activeEmail
                            Surface(
                                onClick = { if (!isCurrent) { onSwitchAccount(email, false, ""); onDismiss() } },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrent) tokens.accentSoftBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "📧 $email ${if (isCurrent) "(Đang dùng)" else ""}",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onRemoveAccount(email) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Xóa hồ sơ", tint = tokens.dangerText, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(18.dp))
                        Text("Đồng bộ tài khoản giữa PC & Điện thoại", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Xuất gói đồng bộ (gồm lịch, giao diện, ảnh nền, icon & bảo mật) để nạp sang thiết bị khác.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (bundle.security.enabled) {
                                    pendingPinAction = "export_file"
                                } else {
                                    val pkg = onBuildSyncPackage(null)
                                    if (pkg != null) {
                                        pendingSyncPayload = pkg
                                        val safeName = activeEmail.ifBlank { "khach" }.replace(Regex("[^a-zA-Z0-9@._-]"), "_")
                                        syncCreator.launch("dong-bo-$safeName.tgbsync")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Xuất file đồng bộ", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }

                        OutlinedButton(
                            onClick = {
                                if (bundle.security.enabled) {
                                    pendingPinAction = "export_copy"
                                } else {
                                    val pkg = onBuildSyncPackage(null)
                                    if (pkg != null) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("TGBSYNC", pkg))
                                        onShowMessage("Yattaaa! Thành công rồi!", "Đã copy mã đồng bộ! Dán ở thiết bị kia để khôi phục nha~", false)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy mã nhanh", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { syncOpener.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Nạp file .tgbsync", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }

                        OutlinedButton(
                            onClick = { pasteSyncVisible = !pasteSyncVisible },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Dán mã đồng bộ", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }

                    if (pasteSyncVisible) {
                        OutlinedTextField(
                            value = pasteSyncText,
                            onValueChange = { pasteSyncText = it },
                            label = { Text("Dán chuỗi TGBSYNC:... từ thiết bị kia vào đây") },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (pasteSyncText.isNotBlank()) {
                                    try {
                                        val encrypted = BackupSyncManager.isSyncPackageEncrypted(pasteSyncText)
                                        if (encrypted) {
                                            pendingSyncPayload = pasteSyncText
                                            pendingPinAction = "import_sync"
                                        } else {
                                            if (onImportSyncPackage(pasteSyncText, null)) onDismiss()
                                            else onShowMessage("Ehhh?! Hình như có gì đó sai sai...", "Oopsie~ Kiểm tra lại chuỗi đồng bộ rồi thử lại nhé!", true)
                                        }
                                    } catch (_: Exception) {
                                        onShowMessage("Oopsie~ Thử lại một lần nữa nhé!", "Mã đồng bộ chưa đúng định dạng rồi nè~", true)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Khôi phục tài khoản từ mã", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityPinDialog(
    title: String,
    subtitle: String,
    allowCancel: Boolean,
    cancelLabel: String = "Hủy",
    onDismiss: () -> Unit,
    onSubmit: suspend (String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val tokens = LocalAppThemeTokens.current
    var input by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (allowCancel) onDismiss() }) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = tokens.accentSoftBg, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = tokens.accentText, modifier = Modifier.padding(9.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; errorMsg = null },
                    label = { Text("Nhập mật khẩu / mã PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg, color = tokens.dangerText) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (allowCancel) {
                        TextButton(onClick = onDismiss) { Text(cancelLabel) }
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onSubmit(input)
                                if (!ok) errorMsg = "Ehhh?! Hình như có gì đó sai sai... Mật khẩu / mã PIN chưa đúng nè~"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentPrimary, contentColor = tokens.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Mở khóa", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
