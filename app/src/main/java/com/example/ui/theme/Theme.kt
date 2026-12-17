package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.model.SurfaceMode
import com.example.model.ThemeSettings
import kotlin.math.roundToInt

@Immutable
data class AppThemeTokens(
    val isDark: Boolean = false,
    val isBackdropDark: Boolean = false,
    val accentPrimary: Color = IndigoAccent,
    val onAccent: Color = Color.White,
    val accentText: Color = Color(0xFF4338CA),
    val accentSoftBg: Color = Color(0x1F4F46E5),
    val successText: Color = Color(0xFF047857),
    val warningText: Color = Color(0xFFB45309),
    val dangerText: Color = Color(0xFFBE123C),
    val infoText: Color = Color(0xFF0369A1),
    val bonusText: Color = Color(0xFF6D28D9),
    val glassSurface: Color = Color(0xE6FFFFFF),
    val glassSubSurface: Color = Color(0xDDF8FAFC),
    val cardBorder: Color = Color(0x99FFFFFF),
    val cardRadius: Dp = 16.dp
)

val LocalAppThemeTokens = staticCompositionLocalOf { AppThemeTokens() }

private fun shiftLightness(argb: Int, delta: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[2] = (hsl[2] + delta).coerceIn(0.05f, 0.96f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun ensureContrastColor(
    fgArgb: Int,
    bgArgb: Int,
    bgIsDark: Boolean,
    minContrast: Double = 4.6
): Color {
    if (ColorUtils.calculateContrast(fgArgb, bgArgb) >= minContrast) {
        return Color(fgArgb)
    }
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(fgArgb, hsl)
    val startL = hsl[2]
    val targetL = if (bgIsDark) 0.96f else 0.08f
    for (step in 1..14) {
        val t = step / 14f
        hsl[2] = startL + (targetL - startL) * t
        val candidate = ColorUtils.HSLToColor(hsl)
        if (ColorUtils.calculateContrast(candidate, bgArgb) >= minContrast) {
            return Color(candidate)
        }
    }
    return if (bgIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
}

private data class ComputedThemeBundle(
    val tokens: AppThemeTokens,
    val colorScheme: androidx.compose.material3.ColorScheme,
    val shapes: Shapes
)

@Composable
fun ThoiGianBieuTheme(
    themeSettings: ThemeSettings,
    content: @Composable () -> Unit
) {
    val computed = remember(themeSettings) {
        val hasPhotoBg = themeSettings.customImagePath.isNotBlank() || themeSettings.useBundledWallpaper

        val rawBackdropArgb = when {
            themeSettings.customImagePath.isNotBlank() ->
                if (themeSettings.autoDarkFromImage) 0xFF0F172A.toInt() else 0xFFF1F5F9.toInt()
            themeSettings.useBundledWallpaper -> 0xFFD8C6D0.toInt()
            themeSettings.customBgColorHex != null -> themeSettings.customBgColorHex.toInt()
            else -> {
                val presetColors = presetGradientColors(themeSettings.preset)
                presetColors[presetColors.size / 2].toArgb()
            }
        }

        val rawBackdropIsDark = ColorUtils.calculateLuminance(rawBackdropArgb) < 0.36
        val overlayRawAlpha = themeSettings.overlayPercent / 100f
        val overlayEffectiveAlpha = if (hasPhotoBg) overlayRawAlpha.coerceAtLeast(0.18f) else overlayRawAlpha
        val overlayTintArgb = if (rawBackdropIsDark) {
            ColorUtils.setAlphaComponent(0xFF0F172A.toInt(), (overlayEffectiveAlpha * 255).roundToInt().coerceIn(0, 255))
        } else {
            ColorUtils.setAlphaComponent(0xFFF8FAFC.toInt(), (overlayEffectiveAlpha * 0.72f * 255).roundToInt().coerceIn(0, 255))
        }
        val effectiveBackdropArgb = ColorUtils.compositeColors(overlayTintArgb, rawBackdropArgb)
        val isBackdropDark = ColorUtils.calculateContrast(0xFFF8FAFC.toInt(), effectiveBackdropArgb) >
            ColorUtils.calculateContrast(0xFF0F172A.toInt(), effectiveBackdropArgb)

        val effectiveOpacity = if (hasPhotoBg) themeSettings.cardOpacityPercent.coerceIn(70, 98) else themeSettings.cardOpacityPercent.coerceIn(45, 98)
        val alpha = effectiveOpacity / 100f

        val customCardArgb = themeSettings.customCardColorHex?.toInt()
        val desiredDarkFromMode = when (themeSettings.surfaceMode) {
            SurfaceMode.DARK -> true
            SurfaceMode.LIGHT -> false
            SurfaceMode.AUTO -> when {
                customCardArgb != null -> ColorUtils.calculateContrast(0xFFF8FAFC.toInt(), customCardArgb) >
                    ColorUtils.calculateContrast(0xFF0F172A.toInt(), customCardArgb)
                else -> isBackdropDark
            }
        }

        val cardBaseArgb = customCardArgb ?: if (desiredDarkFromMode) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
        val compositeCardArgb = ColorUtils.compositeColors(
            ColorUtils.setAlphaComponent(cardBaseArgb, (alpha * 255).roundToInt().coerceIn(0, 255)),
            effectiveBackdropArgb
        )
        val isDark = ColorUtils.calculateContrast(0xFFF8FAFC.toInt(), compositeCardArgb) >
            ColorUtils.calculateContrast(0xFF0F172A.toInt(), compositeCardArgb)

        val rawAccentHex = themeSettings.accentColorHex ?: themeSettings.preset.defaultAccentHex
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rawAccentHex.toInt(), hsl)
        val safeSat = hsl[1].coerceIn(0.35f, 0.85f)
        val btnColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], safeSat, hsl[2].coerceIn(0.28f, 0.62f))))
        val btnArgb = btnColor.toArgb()
        val onAccentColor = if (ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), btnArgb) >= 3.8) {
            Color.White
        } else {
            Color(0xFF0F172A)
        }

        val accentTextColor = ensureContrastColor(rawAccentHex.toInt(), compositeCardArgb, isDark, minContrast = 4.6)
        val softBg = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], safeSat, if (isDark) 0.62f else 0.50f)))
            .copy(alpha = if (isDark) 0.22f else 0.13f)

        val successTextColor = ensureContrastColor(
            if (isDark) 0xFF34D399.toInt() else 0xFF047857.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 4.6
        )
        val warningTextColor = ensureContrastColor(
            if (isDark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 4.6
        )
        val dangerTextColor = ensureContrastColor(
            if (isDark) 0xFFFB7185.toInt() else 0xFFBE123C.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 4.6
        )
        val infoTextColor = ensureContrastColor(
            if (isDark) 0xFF38BDF8.toInt() else 0xFF0369A1.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 4.6
        )
        val bonusTextColor = ensureContrastColor(
            if (isDark) 0xFFC4B5FD.toInt() else 0xFF6D28D9.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 4.6
        )

        val cardBaseColor = Color(cardBaseArgb)
        val compositeCardColor = Color(compositeCardArgb)
        val cardSubBaseColor = customCardArgb?.let {
            shiftLightness(it, if (isDark) 0.07f else -0.05f)
        } ?: if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)

        val surfaceColor = compositeCardColor
        val surfaceVariantColor = shiftLightness(compositeCardArgb, if (isDark) 0.08f else -0.06f)
        val surfaceVariantArgb = surfaceVariantColor.toArgb()

        val onSurfaceColor = if (isDark) {
            if (ColorUtils.calculateContrast(0xFFF8FAFC.toInt(), compositeCardArgb) >= 4.5) Color(0xFFF8FAFC) else Color.White
        } else {
            if (ColorUtils.calculateContrast(0xFF0F172A.toInt(), compositeCardArgb) >= 4.5) Color(0xFF0F172A) else Color(0xFF020617)
        }
        val onSurfaceVariantColor = ensureContrastColor(
            if (isDark) 0xFFCBD5E1.toInt() else 0xFF475569.toInt(),
            surfaceVariantArgb,
            isDark,
            minContrast = 4.6
        )
        val outlineColor = ensureContrastColor(
            if (isDark) 0xFF475569.toInt() else 0xFF94A3B8.toInt(),
            compositeCardArgb,
            isDark,
            minContrast = 1.8
        )

        val tokens = AppThemeTokens(
            isDark = isDark,
            isBackdropDark = isBackdropDark,
            accentPrimary = btnColor,
            onAccent = onAccentColor,
            accentText = accentTextColor,
            accentSoftBg = softBg,
            successText = successTextColor,
            warningText = warningTextColor,
            dangerText = dangerTextColor,
            infoText = infoTextColor,
            bonusText = bonusTextColor,
            glassSurface = cardBaseColor.copy(alpha = alpha),
            glassSubSurface = cardSubBaseColor.copy(alpha = (alpha * 0.94f).coerceAtMost(0.96f)),
            cardBorder = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.30f) else Color.White.copy(alpha = 0.78f),
            cardRadius = themeSettings.cardRadiusDp.coerceIn(6, 28).dp
        )

        val colorScheme = if (isDark) {
            darkColorScheme(
                primary = btnColor,
                onPrimary = onAccentColor,
                primaryContainer = softBg,
                onPrimaryContainer = accentTextColor,
                secondary = EmeraldSuccess,
                onSecondary = Color.White,
                tertiary = AmberReward,
                background = Color(effectiveBackdropArgb),
                onBackground = if (isBackdropDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = surfaceVariantColor,
                onSurfaceVariant = onSurfaceVariantColor,
                outline = outlineColor
            )
        } else {
            lightColorScheme(
                primary = btnColor,
                onPrimary = onAccentColor,
                primaryContainer = softBg,
                onPrimaryContainer = accentTextColor,
                secondary = EmeraldSuccess,
                onSecondary = Color.White,
                tertiary = AmberReward,
                background = Color(effectiveBackdropArgb),
                onBackground = if (isBackdropDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                surface = surfaceColor,
                onSurface = onSurfaceColor,
                surfaceVariant = surfaceVariantColor,
                onSurfaceVariant = onSurfaceVariantColor,
                outline = outlineColor
            )
        }

        val shapes = Shapes(
            small = RoundedCornerShape((themeSettings.cardRadiusDp * 0.65f).dp),
            medium = RoundedCornerShape(tokens.cardRadius),
            large = RoundedCornerShape((themeSettings.cardRadiusDp + 4).dp)
        )

        ComputedThemeBundle(tokens = tokens, colorScheme = colorScheme, shapes = shapes)
    }

    CompositionLocalProvider(LocalAppThemeTokens provides computed.tokens) {
        MaterialTheme(
            colorScheme = computed.colorScheme,
            typography = AppTypography,
            shapes = computed.shapes,
            content = content
        )
    }
}
