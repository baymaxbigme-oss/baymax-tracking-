package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AhaVoiceLine
import com.example.audio.VoiceSyncSample
import com.example.viewmodel.BaymaxieMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class AutoReactionPose {
    CHEER,
    SHY,
    BLUSH
}

enum class CompanionPoseOverride(val label: String) {
    AUTO("Tự động"),
    IDLE("Đứng nghỉ"),
    IDLE_HIP("Chống hông"),
    IDLE_HAIR("Vuốt tóc"),
    IDLE_CLASP("Chắp tay"),
    HAPPY("Vẫy tay"),
    CHEER("Cổ vũ"),
    SHY("Ngại ngùng"),
    BLUSH("Đỏ mặt"),
    THINKING("Suy nghĩ"),
    TALKING("Đang nói")
}

private val IDLE_ANIMATION_SEQUENCE = listOf(
    R.drawable.img_ani_idle,
    R.drawable.img_ani_idle_hip,
    R.drawable.img_ani_idle_hair,
    R.drawable.img_ani_idle_clasp
)

private val ALL_POSE_RES_IDS = listOf(
    R.drawable.img_ani_idle,
    R.drawable.img_ani_idle_hip,
    R.drawable.img_ani_idle_hair,
    R.drawable.img_ani_idle_clasp,
    R.drawable.img_ani_happy,
    R.drawable.img_ani_cheer,
    R.drawable.img_ani_shy,
    R.drawable.img_ani_blush,
    R.drawable.img_ani_thinking,
    R.drawable.img_ani_talking
)

private data class OrbitFrameSpec(
    val resId: Int,
    val zoom: Float,
    val shiftY: Float
)

// Ordered strictly by continuous facing-direction turntable progression (0° -> 60° -> 120° -> 180° -> 240° -> 300°)
private val ORBIT_3D_SPECS = listOf(
    OrbitFrameSpec(R.drawable.img_ani_idle, zoom = 1.13f, shiftY = -12f),
    OrbitFrameSpec(R.drawable.img_ani_rot_060_1798731579018, zoom = 1.07f, shiftY = 4f),
    OrbitFrameSpec(R.drawable.img_ani_rot_240_1798731582863, zoom = 1.11f, shiftY = 0f),
    OrbitFrameSpec(R.drawable.img_ani_rot_180_1798731579692, zoom = 1.12f, shiftY = -4f),
    OrbitFrameSpec(R.drawable.img_ani_rot_120_1798731580833, zoom = 1.08f, shiftY = 4f),
    OrbitFrameSpec(R.drawable.img_ani_rot_300_1798731582569, zoom = 1.08f, shiftY = 4f)
)

private val STAR_COLORS = arrayOf(
    Color.White,
    Color(0xFFC4B5FD),
    Color(0xFF67E8F9),
    Color(0xFFF9A8D4)
)

private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radius: Float,
    val phaseOffset: Float,
    val isCrossStar: Boolean,
    val tintIndex: Int
)

private data class FloatingEmote(
    val symbol: String,
    val color: Color,
    val xFrac: Float,
    val yFrac: Float,
    val phaseOffset: Float
)

/**
 * Exact voice-line pose choreography synced to playback progress fraction (`0f..1f`).
 */
private fun choreographedPoseForVoice(line: AhaVoiceLine, progress: Float): Int = when (line) {
    AhaVoiceLine.OPEN -> when {
        progress < 0.42f -> R.drawable.img_ani_talking
        progress < 0.76f -> R.drawable.img_ani_happy
        else -> R.drawable.img_ani_cheer
    }
    AhaVoiceLine.TEASE -> when {
        progress < 0.34f -> R.drawable.img_ani_idle_hip
        progress < 0.72f -> R.drawable.img_ani_talking
        else -> R.drawable.img_ani_happy
    }
    AhaVoiceLine.CHEER -> when {
        progress < 0.28f -> R.drawable.img_ani_happy
        else -> R.drawable.img_ani_cheer
    }
    AhaVoiceLine.REWARD -> when {
        progress < 0.34f -> R.drawable.img_ani_talking
        progress < 0.68f -> R.drawable.img_ani_happy
        else -> R.drawable.img_ani_cheer
    }
    AhaVoiceLine.STORY -> when {
        progress < 0.38f -> R.drawable.img_ani_talking
        progress < 0.70f -> R.drawable.img_ani_cheer
        else -> R.drawable.img_ani_happy
    }
    AhaVoiceLine.SHY -> when {
        progress < 0.48f -> R.drawable.img_ani_shy
        progress < 0.82f -> R.drawable.img_ani_blush
        else -> R.drawable.img_ani_shy
    }
    AhaVoiceLine.GASP -> when {
        progress < 0.58f -> R.drawable.img_ani_blush
        else -> R.drawable.img_ani_shy
    }
    AhaVoiceLine.SOFT -> when {
        progress < 0.35f -> R.drawable.img_ani_idle_hair
        progress < 0.74f -> R.drawable.img_ani_talking
        else -> R.drawable.img_ani_idle_clasp
    }
}

private fun decodeOptimizedPoseBitmap(
    resources: android.content.res.Resources,
    resId: Int,
    targetMaxHeight: Int
): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, resId, bounds)
    var sampleSize = 1
    val srcH = bounds.outHeight
    if (srcH > targetMaxHeight && targetMaxHeight > 0) {
        while (srcH / (sampleSize * 2) >= targetMaxHeight) {
            sampleSize *= 2
        }
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
        inDither = true
    }
    val bmp = BitmapFactory.decodeResource(resources, resId, opts) ?: return null
    return bmp.asImageBitmap().also { it.prepareToDraw() }
}

private fun DrawScope.drawTopCenteredCropped(
    bitmap: ImageBitmap,
    zoom: Float,
    shiftXPx: Float = 0f,
    shiftYPx: Float,
    alpha: Float
) {
    val cw = size.width
    val ch = size.height
    if (cw <= 0f || ch <= 0f || alpha <= 0.001f) return
    val baseScale = max(cw / bitmap.width.toFloat(), ch / bitmap.height.toFloat())
    val scale = baseScale * zoom
    val dstW = (bitmap.width * scale).roundToInt()
    val dstH = (bitmap.height * scale).roundToInt()
    val dstX = ((cw - dstW) * 0.5f + shiftXPx).roundToInt()
    val dstY = shiftYPx.roundToInt()
    drawImage(
        image = bitmap,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Low
    )
}

@Composable
fun FullScreenAniCompanion(
    mood: BaymaxieMood,
    isSpeaking: Boolean,
    isTtsSpeaking: Boolean = false,
    ttsWordPulseTick: Int = 0,
    poseOverride: CompanionPoseOverride,
    autoReaction: AutoReactionPose? = null,
    sampleVoiceSync: (Float) -> VoiceSyncSample = {
        VoiceSyncSample(line = null, isPlaying = false, energy = 0f, progressFraction = 0f)
    },
    onPoseResetAuto: () -> Unit = {},
    onTapCompanion: () -> Unit,
    onTapCombo: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val isPreview = LocalInspectionMode.current

    // Deterministic lightweight starfield (zero per-frame allocations)
    val stars = remember {
        val rng = Random(108)
        List(40) { idx ->
            StarSpec(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radius = when {
                    idx < 5 -> 3.5f + rng.nextFloat() * 1.6f
                    idx < 14 -> 1.8f + rng.nextFloat() * 1.1f
                    else -> 0.9f + rng.nextFloat() * 1.0f
                },
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                isCrossStar = idx < 6,
                tintIndex = idx % 4
            )
        }
    }

    // Load initial pose immediately, then stream remaining GPU-ready RGB_565 textures in background
    var poseBitmaps by remember { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    var orbitBitmaps by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }

    LaunchedEffect(isPreview) {
        if (isPreview) return@LaunchedEffect
        val resources = context.resources
        val dm = resources.displayMetrics
        val targetMaxH = max(dm.heightPixels, 1280).coerceAtMost(1440)

        // 1. Decode default hero frame immediately so first frame renders with zero visible stutter
        val initialMap = withContext(Dispatchers.IO) {
            val map = HashMap<Int, ImageBitmap>(1)
            decodeOptimizedPoseBitmap(resources, R.drawable.img_ani_idle, targetMaxH)?.let {
                map[R.drawable.img_ani_idle] = it
            }
            map
        }
        poseBitmaps = initialMap

        // 2. Decode remaining expression + 360° orbit angles in background
        val fullMap = withContext(Dispatchers.IO) {
            val map = HashMap<Int, ImageBitmap>(initialMap)
            val restIds = (ORBIT_3D_SPECS.map { it.resId } + ALL_POSE_RES_IDS)
                .distinct()
                .filter { !map.containsKey(it) }
            for (resId in restIds) {
                try {
                    decodeOptimizedPoseBitmap(resources, resId, targetMaxH)?.let { img ->
                        map[resId] = img
                    }
                } catch (_: Throwable) {
                }
            }
            map
        }
        poseBitmaps = fullMap
        orbitBitmaps = ORBIT_3D_SPECS.mapNotNull { fullMap[it.resId] }
    }

    // Zero-recomposition 120Hz 360° swipe & inertial spin states
    val isSwiping360State = remember { mutableStateOf(false) }
    val isDraggingState = remember { mutableStateOf(false) }
    val anglePosState = remember { mutableFloatStateOf(0f) }
    val dragVelocityState = remember { mutableFloatStateOf(0f) }
    val lastDragEndTimeState = remember { mutableFloatStateOf(-100f) }

    // Playful tap combo reaction: Happy Wave -> Cheer -> Shy -> Blush!
    var tapCount by remember { mutableIntStateOf(0) }
    var tapCombo by remember { mutableIntStateOf(0) }
    var tapReactionPose by remember { mutableStateOf<Int?>(null) }
    var tapHopActive by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            val nextPose = when (tapCombo % 4) {
                1 -> R.drawable.img_ani_happy
                2 -> R.drawable.img_ani_cheer
                3 -> R.drawable.img_ani_shy
                else -> R.drawable.img_ani_blush
            }
            tapReactionPose = nextPose
            tapHopActive = true
            delay(165L)
            tapHopActive = false
            delay(2800L)
            tapReactionPose = null
            delay(2200L)
            tapCombo = 0
        }
    }

    // Exit 360° swipe mode smoothly when user sends a message / Aeon•Aha reacts / chooses a pose
    LaunchedEffect(isSpeaking, mood, poseOverride, autoReaction) {
        if (isSwiping360State.value && (isSpeaking || mood == BaymaxieMood.THINKING || autoReaction != null || poseOverride != CompanionPoseOverride.AUTO)) {
            isSwiping360State.value = false
            anglePosState.floatValue = 0f
            dragVelocityState.floatValue = 0f
        }
    }

    // Streaming/TTS pose alternation when no .ogg voice pack line is driving choreography
    var talkingFrameIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(isSpeaking, poseOverride) {
        if (isSpeaking && poseOverride == CompanionPoseOverride.AUTO) {
            while (true) {
                talkingFrameIndex = 0
                delay(1800L)
                talkingFrameIndex = 1
                delay(1150L)
                talkingFrameIndex = 0
                delay(1750L)
                talkingFrameIndex = 2
                delay(1150L)
            }
        } else {
            talkingFrameIndex = 0
        }
    }

    // Automatically cycle through the 4 clean 3D idle animations
    var idlePoseIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(mood, isSpeaking, poseOverride, tapReactionPose, autoReaction) {
        if (poseOverride == CompanionPoseOverride.AUTO && mood == BaymaxieMood.IDLE && !isSpeaking && tapReactionPose == null && autoReaction == null) {
            while (true) {
                delay(4800L)
                if (!isSwiping360State.value) {
                    idlePoseIndex = (idlePoseIndex + 1) % IDLE_ANIMATION_SEQUENCE.size
                }
            }
        }
    }

    // Base fallback pose (overridden in real-time by voice choreography inside withFrameNanos when .ogg plays!)
    val fallbackPoseId = when (poseOverride) {
        CompanionPoseOverride.IDLE -> R.drawable.img_ani_idle
        CompanionPoseOverride.IDLE_HIP -> R.drawable.img_ani_idle_hip
        CompanionPoseOverride.IDLE_HAIR -> R.drawable.img_ani_idle_hair
        CompanionPoseOverride.IDLE_CLASP -> R.drawable.img_ani_idle_clasp
        CompanionPoseOverride.HAPPY -> R.drawable.img_ani_happy
        CompanionPoseOverride.CHEER -> R.drawable.img_ani_cheer
        CompanionPoseOverride.SHY -> R.drawable.img_ani_shy
        CompanionPoseOverride.BLUSH -> R.drawable.img_ani_blush
        CompanionPoseOverride.THINKING -> R.drawable.img_ani_thinking
        CompanionPoseOverride.TALKING -> R.drawable.img_ani_talking
        CompanionPoseOverride.AUTO -> when {
            tapReactionPose != null -> tapReactionPose!!
            isSpeaking -> when (talkingFrameIndex) {
                1 -> R.drawable.img_ani_happy
                2 -> R.drawable.img_ani_cheer
                else -> R.drawable.img_ani_talking
            }
            mood == BaymaxieMood.THINKING -> R.drawable.img_ani_thinking
            autoReaction == AutoReactionPose.BLUSH -> R.drawable.img_ani_blush
            autoReaction == AutoReactionPose.SHY -> R.drawable.img_ani_shy
            autoReaction == AutoReactionPose.CHEER -> R.drawable.img_ani_cheer
            mood == BaymaxieMood.HAPPY -> R.drawable.img_ani_happy
            else -> IDLE_ANIMATION_SEQUENCE[idlePoseIndex]
        }
    }

    // Zero-recomposition pose crossfade & voice-sync states (read only inside Canvas / graphicsLayer!)
    val animTimeState = remember { mutableFloatStateOf(0f) }
    val currentPoseIdState = remember { mutableIntStateOf(fallbackPoseId) }
    val prevPoseIdState = remember { mutableIntStateOf(fallbackPoseId) }
    val poseBlendAlphaState = remember { mutableFloatStateOf(1f) }
    val voiceEnergyState = remember { mutableFloatStateOf(0f) }
    val voicePlayingLiveState = remember { mutableStateOf(false) }

    // Keep latest parameters accessible inside single infinite withFrameNanos loop without restarting it
    val latestFallbackPoseState = remember { mutableIntStateOf(fallbackPoseId) }
    latestFallbackPoseState.intValue = fallbackPoseId
    val latestPoseOverrideState = remember { mutableStateOf(poseOverride) }
    latestPoseOverrideState.value = poseOverride
    val latestIsSpeakingState = remember { mutableStateOf(isSpeaking) }
    latestIsSpeakingState.value = isSpeaking
    val latestIsTtsSpeakingState = remember { mutableStateOf(isTtsSpeaking) }
    latestIsTtsSpeakingState.value = isTtsSpeaking
    val latestHasTapPoseState = remember { mutableStateOf(tapReactionPose != null) }
    latestHasTapPoseState.value = tapReactionPose != null
    val lastTtsWordTick = remember { mutableIntStateOf(ttsWordPulseTick) }
    val lastTtsWordTime = remember { mutableFloatStateOf(-10f) }
    if (ttsWordPulseTick != lastTtsWordTick.intValue) {
        lastTtsWordTick.intValue = ttsWordPulseTick
        lastTtsWordTime.floatValue = animTimeState.floatValue
    }

    // Track current visible pose for subtle aura & emotes without driving per-frame recomposition
    var visualPoseForMood by remember { mutableIntStateOf(fallbackPoseId) }

    val isJoyful = visualPoseForMood == R.drawable.img_ani_happy
    val isCheer = visualPoseForMood == R.drawable.img_ani_cheer
    val isShy = visualPoseForMood == R.drawable.img_ani_shy
    val isBlush = visualPoseForMood == R.drawable.img_ani_blush
    val isThinkingPose = visualPoseForMood == R.drawable.img_ani_thinking
    val isTalkingPose = visualPoseForMood == R.drawable.img_ani_talking

    val auraColor by animateColorAsState(
        targetValue = when {
            isBlush -> Color(0xFFFB7185)
            isShy -> Color(0xFFFDA4AF)
            isCheer -> Color(0xFFFBBF24)
            isSpeaking || isTalkingPose -> Color(0xFFF472B6)
            isThinkingPose -> Color(0xFF818CF8)
            isJoyful -> Color(0xFFE879F9)
            else -> Color(0xFFA78BFA)
        },
        animationSpec = tween(420),
        label = "ani_aura_color"
    )

    val hopOffsetState = animateFloatAsState(
        targetValue = if (tapHopActive) -22f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "ani_tap_hop"
    )

    val latestOrbitCountState = remember { mutableIntStateOf(orbitBitmaps.size) }
    latestOrbitCountState.intValue = orbitBitmaps.size

    // Master 120Hz animation loop: zero per-frame recompositions, live audio waveform sync, draw-phase crossfade & 360° physics
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (lastNanos != 0L) {
                val dt = ((now - lastNanos) * 1e-9f).coerceIn(0f, 0.05f)
                val t = animTimeState.floatValue + dt
                animTimeState.floatValue = t

                // 1. Sample exact audio waveform + progress from AhaVoicePlayer
                val sync = sampleVoiceSync(t)
                voicePlayingLiveState.value = sync.isPlaying

                val rawEnergy = when {
                    sync.isPlaying -> sync.energy
                    latestIsTtsSpeakingState.value -> {
                        val sinceWord = (t - lastTtsWordTime.floatValue).coerceAtLeast(0f)
                        val wordImpulse = exp(-sinceWord * 7.5f) * 0.85f
                        val cadence = 0.25f + 0.35f * abs(sin(t * 9.2f))
                        max(wordImpulse, cadence)
                    }
                    latestIsSpeakingState.value -> {
                        0.28f + 0.34f * abs(sin(t * 8.4f))
                    }
                    else -> 0f
                }

                // Fast attack, smooth natural decay for lifelike vocal lip/chest motion
                val prevEnergy = voiceEnergyState.floatValue
                val smoothingRate = if (rawEnergy > prevEnergy) 22f else 11f
                voiceEnergyState.floatValue = prevEnergy + (rawEnergy - prevEnergy) * (smoothingRate * dt).coerceIn(0f, 1f)

                // 2. Decide target pose: live voice choreography overrides generic idle when .ogg plays!
                val desiredPose = if (
                    sync.isPlaying &&
                    sync.line != null &&
                    latestPoseOverrideState.value == CompanionPoseOverride.AUTO &&
                    !latestHasTapPoseState.value
                ) {
                    choreographedPoseForVoice(sync.line, sync.progressFraction)
                } else {
                    latestFallbackPoseState.intValue
                }

                if (desiredPose != currentPoseIdState.intValue) {
                    prevPoseIdState.intValue = currentPoseIdState.intValue
                    currentPoseIdState.intValue = desiredPose
                    poseBlendAlphaState.floatValue = 0f
                    visualPoseForMood = desiredPose
                } else if (poseBlendAlphaState.floatValue < 1f) {
                    val step = (dt / 0.30f) // Silky 300ms crossfade at full native refresh rate
                    poseBlendAlphaState.floatValue = (poseBlendAlphaState.floatValue + step).coerceAtMost(1f)
                }

                // 3. Frame-rate-independent 120Hz exponential spin physics for 360° orbit
                val count = latestOrbitCountState.intValue.toFloat()
                if (isSwiping360State.value && !isDraggingState.value && count > 1f) {
                    var vel = dragVelocityState.floatValue
                    if (abs(vel) > 0.025f) {
                        var pos = anglePosState.floatValue + vel * dt
                        pos = ((pos % count) + count) % count
                        anglePosState.floatValue = pos
                        vel *= exp(-2.35f * dt)
                        dragVelocityState.floatValue = vel
                        lastDragEndTimeState.floatValue = t
                    } else if (t - lastDragEndTimeState.floatValue > 4.2f) {
                        val pos = anglePosState.floatValue
                        val distToZero = if (pos <= count * 0.5f) -pos else (count - pos)
                        if (abs(distToZero) < 0.03f) {
                            anglePosState.floatValue = 0f
                            dragVelocityState.floatValue = 0f
                            isSwiping360State.value = false
                        } else {
                            val step = distToZero * (1f - exp(-5.2f * dt))
                            anglePosState.floatValue = (((pos + step) % count) + count) % count
                        }
                    }
                }
            }
            lastNanos = now
        }
    }

    val emotes = remember(isJoyful, isCheer, isShy, isBlush, isThinkingPose, isSpeaking, isTalkingPose) {
        when {
            isBlush -> listOf(
                FloatingEmote("///", Color(0xFFFB7185), 0.78f, 0.25f, 0.0f),
                FloatingEmote("♡", Color(0xFFFDA4AF), 0.20f, 0.23f, 0.35f),
                FloatingEmote("♡", Color(0xFFF472B6), 0.82f, 0.33f, 0.75f)
            )
            isShy -> listOf(
                FloatingEmote("♡", Color(0xFFF9A8D4), 0.76f, 0.23f, 0.1f),
                FloatingEmote("·", Color(0xFFFBCFE8), 0.21f, 0.28f, 0.6f)
            )
            isCheer -> listOf(
                FloatingEmote("✦", Color(0xFFFDE047), 0.18f, 0.22f, 0.0f),
                FloatingEmote("♪", Color(0xFFF9A8D4), 0.80f, 0.21f, 0.35f),
                FloatingEmote("✦", Color(0xFF67E8F9), 0.84f, 0.35f, 0.7f)
            )
            isJoyful -> listOf(
                FloatingEmote("♡", Color(0xFFF9A8D4), 0.78f, 0.22f, 0.0f),
                FloatingEmote("✦", Color(0xFFFDE047), 0.20f, 0.26f, 0.4f),
                FloatingEmote("♪", Color(0xFF67E8F9), 0.84f, 0.36f, 0.8f)
            )
            isSpeaking || isTalkingPose -> listOf(
                FloatingEmote("♪", Color(0xFFF9A8D4), 0.78f, 0.24f, 0.1f),
                FloatingEmote("✦", Color(0xFFFDE047), 0.20f, 0.29f, 0.55f)
            )
            isThinkingPose -> listOf(
                FloatingEmote("?", Color(0xFF67E8F9), 0.76f, 0.19f, 0.0f),
                FloatingEmote("•", Color(0xFFFDE047), 0.82f, 0.25f, 0.4f),
                FloatingEmote("•", Color(0xFFC4B5FD), 0.70f, 0.27f, 0.7f)
            )
            else -> listOf(
                FloatingEmote("✦", Color(0xFFC4B5FD), 0.79f, 0.24f, 0.25f),
                FloatingEmote("·", Color(0xFF67E8F9), 0.22f, 0.30f, 0.75f)
            )
        }
    }

    val previewPainter = if (isPreview) painterResource(R.drawable.img_ani_idle) else null
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    listOf(
                        Color(0xFF090616),
                        Color(0xFF140E27),
                        Color(0xFF1B1230),
                        Color(0xFF0B0718)
                    )
                )
                onDrawBehind {
                    drawRect(bgBrush)
                }
            }
            .pointerInput(orbitBitmaps.size) {
                if (orbitBitmaps.size < 2) return@pointerInput
                val velocityTracker = VelocityTracker()
                val count = orbitBitmaps.size.toFloat()
                // Scale drag sensitivity smoothly to container width so 1 full swipe ≈ 1 full 360° turn
                val dragScale = count / size.width.coerceAtLeast(360).toFloat() * 1.15f
                detectHorizontalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        isDraggingState.value = true
                        isSwiping360State.value = true
                        dragVelocityState.floatValue = 0f
                        onPoseResetAuto()
                    },
                    onDragEnd = {
                        isDraggingState.value = false
                        val pxPerSec = velocityTracker.calculateVelocity().x
                        dragVelocityState.floatValue = (pxPerSec * dragScale).coerceIn(-12f, 12f)
                        lastDragEndTimeState.floatValue = animTimeState.floatValue
                    },
                    onDragCancel = {
                        isDraggingState.value = false
                        dragVelocityState.floatValue = 0f
                        lastDragEndTimeState.floatValue = animTimeState.floatValue
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val deltaAngles = dragAmount * dragScale
                        anglePosState.floatValue = (((anglePosState.floatValue + deltaAngles) % count) + count) % count
                        dragVelocityState.floatValue = (deltaAngles * 24f).coerceIn(-9f, 9f)
                        lastDragEndTimeState.floatValue = animTimeState.floatValue
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isSwiping360State.value) {
                    isSwiping360State.value = false
                    anglePosState.floatValue = 0f
                    dragVelocityState.floatValue = 0f
                }
                tapCombo += 1
                tapCount += 1
                onTapCombo(tapCombo)
                onTapCompanion()
            }
            .testTag("baymaxie_fullscreen_stage")
    ) {
        if (previewPainter != null) {
            Image(
                painter = previewPainter,
                contentDescription = "Aeon•Aha",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        } else if (poseBitmaps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = auraColor,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(32.dp)
                )
            }
        } else {
            // SINGLE ZERO-RECOMPOSITION 120Hz GPU CANVAS for poses, crossfades, AND 360° orbit!
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = animTimeState.floatValue
                        val energy = voiceEnergyState.floatValue
                        val curPose = currentPoseIdState.intValue
                        val poseIsCheer = curPose == R.drawable.img_ani_cheer
                        val poseIsJoyful = curPose == R.drawable.img_ani_happy
                        val poseIsShy = curPose == R.drawable.img_ani_shy
                        val poseIsBlush = curPose == R.drawable.img_ani_blush
                        val poseIsThinking = curPose == R.drawable.img_ani_thinking

                        val breathSpeed = when {
                            poseIsCheer -> 5.2f
                            energy > 0.1f -> 3.6f
                            poseIsBlush -> 4.2f
                            poseIsJoyful -> 3.2f
                            else -> 1.7f
                        }
                        val breathWave = sin(t * breathSpeed)
                        val vocalChest = energy * 0.018f
                        val vocalBounce = -energy * 10.5f

                        val bobY = when {
                            poseIsCheer -> -abs(sin(t * 4.4f)) * 8.5f + vocalBounce * 0.7f
                            poseIsBlush -> sin(t * 7.2f) * 1.8f + vocalBounce * 0.5f
                            poseIsJoyful -> -abs(sin(t * 2.8f)) * 5.0f + vocalBounce * 0.8f
                            else -> sin(t * 1.45f) * 3.5f + vocalBounce
                        }
                        val swayDeg = when {
                            poseIsCheer -> sin(t * 3.0f) * 1.8f
                            poseIsShy -> -1.3f + sin(t * 1.2f) * 0.8f
                            poseIsBlush -> sin(t * 5.2f) * 0.7f
                            poseIsThinking -> -1.3f + sin(t * 1.1f) * 0.65f
                            poseIsJoyful -> sin(t * 2.1f) * 1.4f
                            else -> sin(t * 0.9f) * 0.85f
                        } + sin(t * 7.2f) * energy * 1.25f

                        val swiping = isSwiping360State.value
                        transformOrigin = TransformOrigin(0.5f, 0.24f)
                        cameraDistance = 20f * density
                        scaleX = 1f - breathWave * 0.005f - vocalChest * 0.45f
                        scaleY = 1f + breathWave * 0.009f + vocalChest
                        translationY = (bobY + hopOffsetState.value) * (density * 0.55f)
                        rotationZ = if (swiping) 0f else swayDeg
                        rotationY = if (swiping) (dragVelocityState.floatValue * 1.15f).coerceIn(-9f, 9f) else 0f
                    }
            ) {
                if (!isSwiping360State.value) {
                    val curId = currentPoseIdState.intValue
                    val prevId = prevPoseIdState.intValue
                    val rawT = poseBlendAlphaState.floatValue
                    // Cubic smoothstep easing for ultra-clean blend
                    val smoothAlpha = rawT * rawT * (3f - 2f * rawT)

                    val curBmp = poseBitmaps[curId] ?: poseBitmaps[R.drawable.img_ani_idle]
                    val prevBmp = poseBitmaps[prevId]

                    if (prevBmp != null && prevId != curId && smoothAlpha < 0.999f) {
                        val prevZoom = if (prevId == R.drawable.img_ani_thinking) 1.03f else 1.13f
                        val prevShift = if (prevId == R.drawable.img_ani_thinking) 0f else -12f * density * 0.55f
                        drawTopCenteredCropped(
                            bitmap = prevBmp,
                            zoom = prevZoom,
                            shiftYPx = prevShift,
                            alpha = 1f - smoothAlpha
                        )
                    }
                    if (curBmp != null) {
                        val curZoom = if (curId == R.drawable.img_ani_thinking) 1.03f else 1.13f
                        val curShift = if (curId == R.drawable.img_ani_thinking) 0f else -12f * density * 0.55f
                        drawTopCenteredCropped(
                            bitmap = curBmp,
                            zoom = curZoom,
                            shiftYPx = curShift,
                            alpha = if (prevBmp != null && prevId != curId) smoothAlpha else 1f
                        )
                    }
                } else if (orbitBitmaps.size == ORBIT_3D_SPECS.size) {
                    // 120Hz single-canvas 360° interpolation with cubic easing + horizontal turntable parallax
                    val count = ORBIT_3D_SPECS.size
                    val pos = anglePosState.floatValue
                    val i0 = floor(pos).toInt().mod(count)
                    val i1 = (i0 + 1).mod(count)
                    val frac = pos - floor(pos)
                    val smoothFrac = frac * frac * (3f - 2f * frac)
                    val parallaxPx = 16f * density

                    val spec0 = ORBIT_3D_SPECS[i0]
                    val bmp0 = orbitBitmaps[i0]
                    drawTopCenteredCropped(
                        bitmap = bmp0,
                        zoom = spec0.zoom,
                        shiftXPx = -frac * parallaxPx,
                        shiftYPx = spec0.shiftY * density * 0.55f,
                        alpha = 1f - smoothFrac
                    )
                    if (smoothFrac > 0.004f) {
                        val spec1 = ORBIT_3D_SPECS[i1]
                        val bmp1 = orbitBitmaps[i1]
                        drawTopCenteredCropped(
                            bitmap = bmp1,
                            zoom = spec1.zoom,
                            shiftXPx = (1f - frac) * parallaxPx,
                            shiftYPx = spec1.shiftY * density * 0.55f,
                            alpha = smoothFrac
                        )
                    }
                }
            }
        }

        // Cached subtle radial aura + crisp twinkling stars + cached top/bottom vignettes
        val auraBoost = isBlush || isCheer || isSwiping360State.value || voicePlayingLiveState.value
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val auraCenter = Offset(size.width * 0.5f, size.height * 0.30f)
                    val auraRadius = size.width * 0.72f
                    val cachedAura = Brush.radialGradient(
                        colors = listOf(
                            auraColor.copy(alpha = if (auraBoost) 0.18f else 0.10f),
                            Color.Transparent
                        ),
                        center = auraCenter,
                        radius = auraRadius
                    )
                    val topFade = Brush.verticalGradient(
                        colors = listOf(Color(0x88080514), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.16f
                    )
                    val bottomVignette = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.56f to Color.Transparent,
                            0.76f to Color(0x99120B24),
                            0.90f to Color(0xCC1F132E),
                            1.0f to Color(0xEE110A1E)
                        )
                    )
                    onDrawWithContent {
                        drawCircle(brush = cachedAura, radius = auraRadius, center = auraCenter)
                        drawContent()
                        drawRect(topFade)
                        drawRect(bottomVignette)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val t = animTimeState.floatValue
            val starClock = t * 1.2f + voiceEnergyState.floatValue * 0.4f

            for (i in stars.indices) {
                val star = stars[i]
                val driftX = (star.xFrac * w + t * (if (star.isCrossStar) 3.0f else 1.2f)) % w
                val py = star.yFrac * h
                val twinkle = 0.30f + 0.70f * ((sin(starClock + star.phaseOffset) + 1f) * 0.5f)
                val color = STAR_COLORS[star.tintIndex].copy(
                    alpha = twinkle * if (star.isCrossStar) 0.72f else 0.50f
                )
                if (star.isCrossStar) {
                    val r = star.radius * (0.9f + 0.3f * twinkle)
                    drawLine(
                        color = color,
                        start = Offset(driftX - r, py),
                        end = Offset(driftX + r, py),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = Offset(driftX, py - r),
                        end = Offset(driftX, py + r),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawCircle(color = color, radius = star.radius, center = Offset(driftX, py))
                }
            }
        }

        // Subtle floating anime emotion accents (draw-phase only, zero subcomposition overhead!)
        if (!isSwiping360State.value && containerSize.width > 0 && containerSize.height > 0) {
            val wPx = containerSize.width.toFloat()
            val hPx = containerSize.height.toFloat()
            emotes.forEach { emote ->
                Text(
                    text = emote.symbol,
                    fontSize = if (emote.symbol == "•" || emote.symbol == "·") 22.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = emote.color,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            val energy = voiceEnergyState.floatValue
                            val wave = sin(animTimeState.floatValue * 2.8f + emote.phaseOffset * PI.toFloat())
                            val emoteScale = 1f + energy * 0.22f
                            alpha = (0.48f + 0.42f * ((wave + 1f) * 0.5f) + energy * 0.15f).coerceIn(0f, 1f)
                            translationX = wPx * emote.xFrac
                            translationY = hPx * emote.yFrac + (wave * 7f - energy * 6f) * density
                            scaleX = emoteScale
                            scaleY = emoteScale
                            rotationZ = wave * 12f
                        }
                )
            }
        }
    }
}
