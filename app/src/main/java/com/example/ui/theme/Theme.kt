package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.model.SurfaceMode
import com.example.model.ThemeSettings

@Immutable
data class AppThemeTokens(
    val isDark: Boolean = false,
    val accentPrimary: Color = IndigoAccent,
    val accentText: Color = Color(0xFF4338CA),
    val accentSoftBg: Color = Color(0x1F4F46E5),
    val glassSurface: Color = Color(0xE6FFFFFF),
    val glassSubSurface: Color = Color(0xDDF8FAFC),
    val cardBorder: Color = Color(0x99FFFFFF),
    val cardRadius: Dp = 16.dp
)

val LocalAppThemeTokens = staticCompositionLocalOf { AppThemeTokens() }

@Composable
fun ThoiGianBieuTheme(
    themeSettings: ThemeSettings,
    content: @Composable () -> Unit
) {
    val hasCustomBg = themeSettings.customImagePath.isNotBlank() || themeSettings.useBundledWallpaper
    val isDark = when (themeSettings.surfaceMode) {
        SurfaceMode.DARK -> true
        SurfaceMode.LIGHT -> false
        SurfaceMode.AUTO -> (themeSettings.customImagePath.isBlank() && !themeSettings.useBundledWallpaper && themeSettings.preset.key == "midnight") ||
            (themeSettings.customImagePath.isNotBlank() && themeSettings.autoDarkFromImage)
    }

    val rawHex = themeSettings.accentColorHex ?: themeSettings.preset.defaultAccentHex
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(rawHex.toInt(), hsl)
    val safeSat = hsl[1].coerceIn(0.38f, 0.76f)
    val btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], safeSat, 0.44f)))
    val textColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], safeSat, if (isDark) 0.76f else 0.38f)))
    val softBg = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], safeSat, if (isDark) 0.60f else 0.50f)))
        .copy(alpha = if (isDark) 0.20f else 0.12f)

    val effectiveOpacity = if (hasCustomBg) themeSettings.cardOpacityPercent.coerceIn(70, 98) else themeSettings.cardOpacityPercent.coerceIn(45, 98)
    val alpha = effectiveOpacity / 100f

    val tokens = AppThemeTokens(
        isDark = isDark,
        accentPrimary = btnColor,
        accentText = textColor,
        accentSoftBg = softBg,
        glassSurface = (if (isDark) Color(0xFF0F172A) else Color.White).copy(alpha = alpha),
        glassSubSurface = (if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)).copy(alpha = (alpha * 0.94f).coerceAtMost(0.95f)),
        cardBorder = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.26f) else Color.White.copy(alpha = 0.78f),
        cardRadius = themeSettings.cardRadiusDp.coerceIn(6, 28).dp
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = btnColor,
            onPrimary = Color.White,
            primaryContainer = softBg,
            onPrimaryContainer = textColor,
            secondary = EmeraldSuccess,
            onSecondary = Color.White,
            tertiary = AmberReward,
            background = Color(0xFF0F172A),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF0F172A),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155)
        )
    } else {
        lightColorScheme(
            primary = btnColor,
            onPrimary = Color.White,
            primaryContainer = softBg,
            onPrimaryContainer = textColor,
            secondary = EmeraldSuccess,
            onSecondary = Color.White,
            tertiary = AmberReward,
            background = Color(0xFFF1F5F9),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1)
        )
    }

    val shapes = Shapes(
        small = RoundedCornerShape((themeSettings.cardRadiusDp * 0.65f).dp),
        medium = RoundedCornerShape(tokens.cardRadius),
        large = RoundedCornerShape((themeSettings.cardRadiusDp + 4).dp)
    )

    CompositionLocalProvider(LocalAppThemeTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}
