package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ThemeSettings
import com.example.model.ToastMessage
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.presetGradientColors
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AppWallpaperBackdrop(themeSettings: ThemeSettings, modifier: Modifier = Modifier) {
    val tokens = LocalAppThemeTokens.current
    val hasCustomImage = themeSettings.customImagePath.isNotBlank() && File(themeSettings.customImagePath).exists()
    val hasBundledImage = !hasCustomImage && themeSettings.useBundledWallpaper
    val hasPhotoBg = hasCustomImage || hasBundledImage

    Box(modifier = modifier.fillMaxSize()) {
        when {
            hasCustomImage -> {
                AsyncImage(
                    model = File(themeSettings.customImagePath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            hasBundledImage -> {
                Image(
                    painter = painterResource(id = R.drawable.default_app_wallpaper),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val colors = presetGradientColors(themeSettings.preset)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(colors))
                )
            }
        }
        val rawAlpha = themeSettings.overlayPercent / 100f
        val effectiveAlpha = if (hasPhotoBg) rawAlpha.coerceAtLeast(0.18f) else rawAlpha
        val overlayColor = if (tokens.isDark) {
            Color(0xFF0F172A).copy(alpha = effectiveAlpha)
        } else {
            Color(0xFFF8FAFC).copy(alpha = effectiveAlpha * 0.72f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(overlayColor)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    subSurface: Boolean = false,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(tokens.cardRadius),
        color = if (subSurface) tokens.glassSubSurface else tokens.glassSurface,
        border = BorderStroke(
            1.dp,
            if (tokens.isDark) Color(0xFF94A3B8).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.65f)
        ),
        shadowElevation = if (tokens.isDark) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StripedGradientProgressBar(
    percent: Int,
    accentPrimary: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val fraction = (percent / 100f).coerceIn(0f, 1f)
    val trackBg = if (tokens.isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val trackBorder = if (tokens.isDark) Color(0xFF334155) else Color(0xFFE2E8F0).copy(alpha = 0.8f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, trackBorder, CircleShape)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accentPrimary,
                                Color(0xFF8B5CF6),
                                EmeraldSuccess
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    clipRect {
                        val step = 14.dp.toPx()
                        val strokeW = 6.dp.toPx()
                        val h = size.height
                        var x = -h
                        while (x < size.width + h) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.22f),
                                start = Offset(x, h),
                                end = Offset(x + h, 0f),
                                strokeWidth = strokeW
                            )
                            x += step
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmojiOrImageIcon(
    emoji: String,
    customImagePath: String,
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 20,
    bundledDrawableRes: Int? = null
) {
    when {
        customImagePath.isNotBlank() && File(customImagePath).exists() -> {
            AsyncImage(
                model = File(customImagePath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.clip(RoundedCornerShape(8.dp))
            )
        }
        bundledDrawableRes != null -> {
            Image(
                painter = painterResource(id = bundledDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.clip(RoundedCornerShape(8.dp))
            )
        }
        else -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                Text(text = emoji.ifBlank { "🎁" }, fontSize = fontSizeSp.sp)
            }
        }
    }
}

private data class ConfettiParticle(
    val startXRatio: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(triggerCount: Int, modifier: Modifier = Modifier) {
    if (triggerCount <= 0) return
    var progress by remember(triggerCount) { mutableFloatStateOf(0f) }
    val particles = remember(triggerCount) {
        val palette = listOf(
            Color(0xFF6366F1), Color(0xFF10B981), Color(0xFFF59E0B),
            Color(0xFFEC4899), Color(0xFF06B6D4), Color(0xFF8B5CF6)
        )
        val rnd = Random(triggerCount * 997)
        List(56) {
            val angle = rnd.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 0.25f + rnd.nextFloat() * 0.65f
            ConfettiParticle(
                startXRatio = 0.2f + rnd.nextFloat() * 0.6f,
                vx = cos(angle) * speed * 0.45f,
                vy = sin(angle) * speed * 0.4f - 0.55f,
                size = 6f + rnd.nextFloat() * 8f,
                color = palette[it % palette.size]
            )
        }
    }

    LaunchedEffect(triggerCount) {
        progress = 0f
        val steps = 45
        repeat(steps) {
            progress = (it + 1) / steps.toFloat()
            delay(28)
        }
        progress = 1.1f
    }

    if (progress <= 1.0f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val alpha = (1f - progress).coerceIn(0f, 1f)
            particles.forEach { p ->
                val x = size.width * (p.startXRatio + p.vx * progress)
                val y = size.height * (0.45f + p.vy * progress + 1.15f * progress * progress)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun ToastBanner(toast: ToastMessage?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(3200)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (toast != null) {
            val bg = when {
                toast.isReward -> Brush.horizontalGradient(listOf(AmberReward, Color(0xFFF97316)))
                toast.isError -> Brush.horizontalGradient(listOf(RoseAlert, Color(0xFFBE123C)))
                else -> Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 8.dp,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(bg)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            toast.isReward -> "🎉"
                            toast.isError -> "⚠️"
                            else -> "✅"
                        },
                        fontSize = 18.sp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = toast.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }
    }
}
