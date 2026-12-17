package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private val HUE_RING_COLORS = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CircularColorWheelPicker(
    selectedColorHex: Long,
    quickSwatches: List<Long>,
    onColorChange: (Long) -> Unit,
    onColorCommit: (Long) -> Unit = onColorChange,
    wheelSize: Dp = 188.dp,
    modifier: Modifier = Modifier
) {
    val latestOnColorChange by rememberUpdatedState(onColorChange)
    val latestOnColorCommit by rememberUpdatedState(onColorCommit)

    var hue by remember { mutableFloatStateOf(0f) }
    var sat by remember { mutableFloatStateOf(0f) }
    var value by remember { mutableFloatStateOf(1f) }
    var isInteracting by remember { mutableStateOf(false) }

    LaunchedEffect(selectedColorHex) {
        if (!isInteracting) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(selectedColorHex.toInt(), hsv)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2]
        }
    }

    var hexText by remember(selectedColorHex) {
        mutableStateOf(String.format(Locale.US, "#%06X", selectedColorHex and 0xFFFFFFL))
    }

    var lastEmitMs by remember { mutableLongStateOf(0L) }

    fun emitHsv(h: Float, s: Float, v: Float, isFinal: Boolean) {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        val hex = 0xFF000000L or (argb.toLong() and 0xFFFFFFL)
        hexText = String.format(Locale.US, "#%06X", hex and 0xFFFFFFL)
        val now = System.currentTimeMillis()
        if (isFinal) {
            lastEmitMs = now
            latestOnColorCommit(hex)
        } else if (now - lastEmitMs >= 16L) {
            lastEmitMs = now
            latestOnColorChange(hex)
        }
    }

    val currentColor = Color.hsv(hue, sat, value)
    val isCurrentLight = ColorUtils.calculateLuminance(currentColor.toArgb()) > 0.55

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Circular HSV Color Wheel
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(wheelSize)
                .testTag("color_wheel_canvas")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isInteracting = true

                            fun updateFromPos(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy).coerceAtLeast(1f)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy)
                                val clampedSat = (dist / radius).coerceIn(0f, 1f)
                                val angleDeg = (((atan2(dy, dx) * 180.0 / PI).toFloat()) + 360f) % 360f
                                hue = angleDeg
                                sat = clampedSat
                                emitHsv(hue, sat, value, isFinal = false)
                            }

                            updateFromPos(down.position)
                            down.consume()

                            drag(down.id) { change ->
                                updateFromPos(change.position)
                                change.consume()
                            }

                            isInteracting = false
                            emitHsv(hue, sat, value, isFinal = true)
                        }
                    }
                    .drawWithCache {
                        val radius = min(size.width, size.height) / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val sweepBrush = Brush.sweepGradient(colors = HUE_RING_COLORS, center = center)
                        val radialBrush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius.coerceAtLeast(1f)
                        )
                        val borderStroke = Stroke(width = 2.dp.toPx())
                        val thumbRadius = 10.dp.toPx()
                        val borderInset = 1.dp.toPx()
                        val thumbInset = 4.dp.toPx()
                        onDrawBehind {
                            drawCircle(brush = sweepBrush, radius = radius, center = center)
                            drawCircle(brush = radialBrush, radius = radius, center = center)
                            if (value < 0.99f) {
                                drawCircle(
                                    color = Color.Black.copy(alpha = ((1f - value) * 0.72f).coerceIn(0f, 0.72f)),
                                    radius = radius,
                                    center = center
                                )
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = radius - borderInset,
                                center = center,
                                style = borderStroke
                            )
                            val rad = Math.toRadians(hue.toDouble())
                            val thumbDist = sat * (radius - thumbInset)
                            val tx = center.x + (cos(rad) * thumbDist).toFloat()
                            val ty = center.y + (sin(rad) * thumbDist).toFloat()
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.28f),
                                radius = thumbRadius + 2.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = thumbRadius + 1.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                            drawCircle(
                                color = currentColor,
                                radius = thumbRadius - 1.5.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                        }
                    }
            )
        }

        // Smooth Brightness (Value) Slider Bar
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Độ sáng màu",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val fullHueColor = Color.hsv(hue, sat, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isInteracting = true

                            fun updateBrightness(x: Float) {
                                val pad = 12.dp.toPx()
                                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                value = ((x - pad) / usable).coerceIn(0.06f, 1f)
                                emitHsv(hue, sat, value, isFinal = false)
                            }

                            updateBrightness(down.position.x)
                            down.consume()

                            drag(down.id) { change ->
                                updateBrightness(change.position.x)
                                change.consume()
                            }

                            isInteracting = false
                            emitHsv(hue, sat, value, isFinal = true)
                        }
                    }
            ) {
                val barH = 14.dp.toPx()
                val top = (size.height - barH) / 2f
                val pad = 12.dp.toPx()
                val trackW = (size.width - pad * 2f).coerceAtLeast(1f)

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF0F172A), fullHueColor),
                        startX = pad,
                        endX = pad + trackW
                    ),
                    topLeft = Offset(pad, top),
                    size = androidx.compose.ui.geometry.Size(trackW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barH / 2f, barH / 2f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(pad, top),
                    size = androidx.compose.ui.geometry.Size(trackW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barH / 2f, barH / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )

                val thumbX = pad + trackW * value
                val thumbY = size.height / 2f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.25f),
                    radius = 10.dp.toPx(),
                    center = Offset(thumbX, thumbY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(thumbX, thumbY)
                )
                drawCircle(
                    color = currentColor,
                    radius = 6.5.dp.toPx(),
                    center = Offset(thumbX, thumbY)
                )
            }
        }

        // Live Color Swatch + Hex Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(currentColor)
                    .border(
                        width = 2.dp,
                        color = if (isCurrentLight) MaterialTheme.colorScheme.outline else Color.White,
                        shape = CircleShape
                    )
            )
            OutlinedTextField(
                value = hexText,
                onValueChange = { raw ->
                    val filtered = raw.take(7)
                    hexText = filtered
                    val cleaned = filtered.trim().removePrefix("#")
                    if (cleaned.length == 6) {
                        cleaned.toLongOrNull(16)?.let { rgb ->
                            val fullHex = 0xFF000000L or rgb
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(fullHex.toInt(), hsv)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                            latestOnColorCommit(fullHex)
                        }
                    }
                },
                singleLine = true,
                label = { Text("Mã màu Hex") },
                textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        // Curated Quick Swatches
        if (quickSwatches.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickSwatches.forEach { hex ->
                    val active = (selectedColorHex and 0xFFFFFFL) == (hex and 0xFFFFFFL)
                    Surface(
                        onClick = {
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(hex.toInt(), hsv)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                            hexText = String.format(Locale.US, "#%06X", hex and 0xFFFFFFL)
                            latestOnColorCommit(hex)
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.85f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
