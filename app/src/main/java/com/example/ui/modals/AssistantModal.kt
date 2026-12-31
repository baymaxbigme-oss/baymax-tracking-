package com.example.ui.modals

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AssistantScheduleContext
import com.example.audio.AhaVoiceLine
import com.example.audio.AhaVoicePlayer
import com.example.ui.components.AutoReactionPose
import com.example.ui.components.CompanionPoseOverride
import com.example.ui.components.FullScreenAniCompanion
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseAlert
import com.example.viewmodel.AssistantMessage
import com.example.viewmodel.AssistantUiState
import com.example.viewmodel.BaymaxieMood
import java.util.Locale

private enum class AssistantTopic(val label: String) {
    SCHEDULE("Lịch trình"),
    STUDY("Học tập"),
    CREATIVE("Sáng tạo"),
    LIFE("Đời sống")
}

private val BOLD_MARKDOWN_REGEX = Regex("\\*\\*(.+?)\\*\\*")
private val SPEAK_CLEAN_REGEX = Regex("[*_`~#]")

private fun parseRichMessage(raw: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in BOLD_MARKDOWN_REGEX.findAll(raw)) {
        if (match.range.first > cursor) {
            append(raw.substring(cursor, match.range.first))
        }
        val boldText = match.groupValues[1]
        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
        append(boldText)
        pop()
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}

private val GlassPillBorder = Color.White.copy(alpha = 0.22f)
private val GlassDarkFill = Color(0xFF1F1630).copy(alpha = 0.66f)
private val GlassRoseHighlight = Color(0xFF7C4D5F).copy(alpha = 0.72f)
private val AccentPink = Color(0xFFF9A8D4)
private val AccentViolet = Color(0xFFC4B5FD)

@Composable
fun AssistantDialog(
    messages: List<AssistantMessage>,
    uiState: AssistantUiState,
    mood: BaymaxieMood,
    attachedImageUri: Uri?,
    scheduleContext: AssistantScheduleContext,
    onSendMessage: (String) -> Unit,
    onAttachImage: (Uri?) -> Unit,
    onClearImage: () -> Unit,
    onTapCompanion: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showChatSheet by remember { mutableStateOf(false) }
    var poseOverride by remember { mutableStateOf(CompanionPoseOverride.AUTO) }
    var activeTopic by remember { mutableStateOf(AssistantTopic.SCHEDULE) }
    var ttsEnabled by remember { mutableStateOf(true) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var ttsWordPulseTick by remember { mutableStateOf(0) }
    var isVoiceClipPlaying by remember { mutableStateOf(false) }
    var activeVoiceLine by remember { mutableStateOf<AhaVoiceLine?>(null) }
    var lastSpokenMessageId by remember { mutableStateOf<String?>(null) }
    var replyReaction by remember { mutableStateOf<AutoReactionPose?>(null) }
    var isListeningInApp by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val voicePlayer = remember(context) {
        AhaVoicePlayer(context) { playing ->
            mainHandler.post {
                isVoiceClipPlaying = playing
                if (!playing) activeVoiceLine = null
            }
        }
    }

    fun playVoiceClip(line: AhaVoiceLine, force: Boolean = false) {
        if (!ttsEnabled && !force) return
        runCatching { ttsInstance?.stop() }
        isTtsSpeaking = false
        activeVoiceLine = line
        voicePlayer.play(line)
    }

    DisposableEffect(voicePlayer) {
        onDispose {
            voicePlayer.release()
        }
    }

    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val viLocale = Locale("vi", "VN")
                val result = instance?.setLanguage(viLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    instance?.setLanguage(Locale.getDefault())
                }
                instance?.setSpeechRate(1.02f)
                instance?.setPitch(1.08f)
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            isTtsSpeaking = true
                            ttsWordPulseTick += 1
                        }
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        mainHandler.post { ttsWordPulseTick += 1 }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { isTtsSpeaking = false }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { isTtsSpeaking = false }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        mainHandler.post { isTtsSpeaking = false }
                    }
                })
                ttsInstance = instance
            }
        }
        onDispose {
            runCatching {
                instance?.stop()
                instance?.shutdown()
            }
            ttsInstance = null
            isTtsSpeaking = false
        }
    }

    // Play Aeon•Aha's grand entrance line when opening the screen
    LaunchedEffect(Unit) {
        if (ttsEnabled) {
            playVoiceClip(AhaVoiceLine.OPEN)
        }
    }

    // Automatically speak each new assistant reply and trigger a matching cute 3D expression
    val latestAssistantMessage = remember(messages) {
        messages.lastOrNull { !it.isUser && !it.isError }
    }
    LaunchedEffect(latestAssistantMessage?.id) {
        val msg = latestAssistantMessage ?: return@LaunchedEffect
        val lower = msg.text.lowercase()
        val detected = when {
            listOf("đỏ mặt", "fluster", "ngượng quá", "xấu hổ quá", "tim đập", "blush").any { it in lower } ->
                AutoReactionPose.BLUSH
            listOf("ngại", "ehehe", "đáng yêu", "khen", "cảm ơn senpai", "thích cậu", "mắc cỡ").any { it in lower } ->
                AutoReactionPose.SHY
            listOf("cố lên", "ganbatte", "yatta", "sugoi", "chúc mừng", "tuyệt vời", "làm được", "streak", "chiến thắng", "cổ vũ").any { it in lower } ->
                AutoReactionPose.CHEER
            else -> null
        }
        if (detected != null) {
            replyReaction = detected
            if (ttsEnabled && msg.id != lastSpokenMessageId) {
                lastSpokenMessageId = msg.id
                val clip = when (detected) {
                    AutoReactionPose.BLUSH -> AhaVoiceLine.GASP
                    AutoReactionPose.SHY -> AhaVoiceLine.SHY
                    AutoReactionPose.CHEER -> AhaVoiceLine.CHEER
                }
                playVoiceClip(clip)
            }
            kotlinx.coroutines.delay(5800L)
            if (replyReaction == detected) {
                replyReaction = null
            }
        }
    }
    LaunchedEffect(latestAssistantMessage?.id, ttsEnabled, ttsInstance) {
        val msg = latestAssistantMessage ?: return@LaunchedEffect
        val engine = ttsInstance ?: return@LaunchedEffect
        if (ttsEnabled && msg.id != lastSpokenMessageId && !isVoiceClipPlaying) {
            lastSpokenMessageId = msg.id
            val cleanText = msg.text.replace(SPEAK_CLEAN_REGEX, "").trim()
            if (cleanText.isNotEmpty()) {
                voicePlayer.stop()
                runCatching {
                    engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                }
            }
        }
    }

    val isBusy = uiState is AssistantUiState.Loading || uiState is AssistantUiState.Streaming
    val isSpeakingVisual = uiState is AssistantUiState.Streaming || isTtsSpeaking || isVoiceClipPlaying

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImage(uri)
        }
    }

    // System RecognizerIntent popup fallback launcher
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                poseOverride = CompanionPoseOverride.AUTO
                onSendMessage(spoken)
            }
        }
    }

    fun launchSystemRecognizerFallback() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói gì đó đi khán giả VIP~")
        }
        runCatching {
            speechLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(
                context,
                "Thiết bị chưa cài dịch vụ nhận diện giọng nói Google.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun startInAppListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            launchSystemRecognizerFallback()
            return
        }
        runCatching {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningInApp = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningInApp = false
                }

                override fun onError(error: Int) {
                    isListeningInApp = false
                    if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        launchSystemRecognizerFallback()
                    } else if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        Toast.makeText(context, "Tớ chưa nghe rõ, cậu nói lại gần mic hơn nhé~", Toast.LENGTH_SHORT).show()
                    } else if (error != SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                        Toast.makeText(context, "Không nhận được giọng nói (mã $error).", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningInApp = false
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    if (!spoken.isNullOrEmpty()) {
                        inputText = ""
                        poseOverride = CompanionPoseOverride.AUTO
                        onSendMessage(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    if (!partial.isNullOrEmpty()) {
                        inputText = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            isListeningInApp = true
            recognizer.startListening(listenIntent)
        }.onFailure {
            isListeningInApp = false
            launchSystemRecognizerFallback()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startInAppListening()
        } else {
            launchSystemRecognizerFallback()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    val topicPrompts = remember(
        activeTopic,
        scheduleContext.firstPendingTaskTitle,
        scheduleContext.streakDays,
        scheduleContext.selectedWeek
    ) {
        when (activeTopic) {
            AssistantTopic.SCHEDULE -> {
                val breakdownPrompt = scheduleContext.firstPendingTaskTitle?.let {
                    "Chia nhỏ việc \"$it\" thành 3–4 bước cụ thể giúp tớ nha!"
                } ?: "Gợi ý giúp tớ một thói quen nhỏ dễ làm hôm nay nhé!"
                listOf(
                    "Hôm nay còn gì?" to "Hôm nay tớ còn những việc gì chưa xong? Nhắc ngắn gọn nhé!",
                    "Xếp ưu tiên" to "Dựa vào lịch hôm nay, cậu gợi ý thứ tự ưu tiên làm việc giúp tớ nha!",
                    "Chia nhỏ việc" to breakdownPrompt,
                    "Tổng kết tuần" to "Đánh giá nhanh tiến độ tuần ${scheduleContext.selectedWeek} của tớ và cho lời khuyên nhẹ nhé!"
                )
            }
            AssistantTopic.STUDY -> listOf(
                "Giải thích dễ hiểu" to "Hãy giải thích khái niệm Pomodoro và cách áp dụng học hiệu quả nhất trong 5 ý ngắn!",
                "Tạo quiz 5 câu" to "Đố tớ 5 câu hỏi kiến thức thú vị về khoa học & công nghệ (kèm đáp án ẩn cuối nhé)!",
                "Mẹo nhớ nhanh" to "Cho tớ 3 mẹo ghi nhớ từ vựng tiếng Anh lâu quên nhất đi!",
                "Lên lộ trình học" to "Gợi ý lộ trình tự học 7 ngày để rèn thói quen tập trung sâu mỗi ngày 60 phút!"
            )
            AssistantTopic.CREATIVE -> listOf(
                "Viết caption hay" to "Viết giúp tớ 3 caption dễ thương ngắn gọn về một ngày học tập/làm việc chăm chỉ!",
                "Brainstorm ý tưởng" to "Gợi ý cho tớ 5 ý tưởng dự án cá nhân hoặc hoạt động thú vị cuối tuần!",
                "Soạn tin nhắn" to "Giúp tớ soạn một tin nhắn lịch sự, tự nhiên để xin dời lịch hẹn!",
                "Đặt câu chuyện" to "Kể một mẩu chuyện anime ngắn 4–5 câu về một công chúa lễ hội vũ trụ nhé!"
            )
            AssistantTopic.LIFE -> listOf(
                "Tiếp lửa Streak!" to "Tớ đang giữ streak ${scheduleContext.streakDays} ngày nè, động viên tớ thật dễ thương kiểu anime đi!",
                "Gợi ý ăn ngon" to "Hôm nay nên ăn món gì vừa ngon vừa đủ năng lượng cho ngày bận rộn? Gợi ý 3 món!",
                "Mẹo ngủ ngon" to "Cho tớ 4 thói quen nhỏ trước khi ngủ giúp sáng mai dậy tỉnh táo hơn nhé!",
                "Tâm sự chút nha" to "Hôm nay tớ hơi mệt một chút, cậu nói vài lời an ủi nhẹ nhàng với tớ đi~"
            )
        }
    }

    LaunchedEffect(messages.size, uiState, showChatSheet) {
        if (showChatSheet) {
            val extra = if (isBusy) 1 else 0
            val total = messages.size + extra
            if (total > 0) {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    fun submitInput() {
        val text = inputText.trim()
        if ((text.isNotEmpty() || attachedImageUri != null) && !isBusy) {
            inputText = ""
            poseOverride = CompanionPoseOverride.AUTO
            onSendMessage(text)
        }
    }

    fun stopAllActivity() {
        runCatching { ttsInstance?.stop() }
        voicePlayer.stop()
        isTtsSpeaking = false
        isVoiceClipPlaying = false
        activeVoiceLine = null
        onStop()
    }

    fun launchVoiceInput() {
        if (isListeningInApp) {
            runCatching { speechRecognizer?.stopListening() }
            isListeningInApp = false
            return
        }
        if (isBusy) {
            stopAllActivity()
        } else {
            runCatching { ttsInstance?.stop() }
            voicePlayer.stop()
            isTtsSpeaking = false
            isVoiceClipPlaying = false
            activeVoiceLine = null
        }

        val hasAudioPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            if (hasAudioPermission) {
                startInAppListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            launchSystemRecognizerFallback()
        }
    }

    val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_baymaxie_avatar) else null

    // Live floating subtitle text over the character's lower silhouette
    val liveSubtitleText = when (uiState) {
        is AssistantUiState.Streaming -> uiState.text
        is AssistantUiState.Loading -> null
        is AssistantUiState.Error -> uiState.message
        AssistantUiState.Idle -> messages.lastOrNull { !it.isUser }?.text
    }

    Dialog(
        onDismissRequest = {
            if (showChatSheet) {
                showChatSheet = false
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090616))
                .testTag("assistant_dialog")
        ) {
            // Request highest supported display refresh rate (90Hz/120Hz) on the Dialog's own Window
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            LaunchedEffect(dialogWindow) {
                dialogWindow?.let { win ->
                    runCatching {
                        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            win.context.display
                        } else {
                            @Suppress("DEPRECATION")
                            win.windowManager.defaultDisplay
                        } ?: return@let
                        val activeMode = display.mode ?: return@let
                        val bestMode = display.supportedModes
                            .filter {
                                it.physicalWidth == activeMode.physicalWidth &&
                                    it.physicalHeight == activeMode.physicalHeight
                            }
                            .maxByOrNull { it.refreshRate } ?: return@let
                        val attrs = win.attributes
                        if (attrs.preferredDisplayModeId != bestMode.modeId ||
                            attrs.preferredRefreshRate != bestMode.refreshRate
                        ) {
                            attrs.preferredDisplayModeId = bestMode.modeId
                            attrs.preferredRefreshRate = bestMode.refreshRate
                            win.attributes = attrs
                        }
                    }
                }
            }
            // 1. High-FPS 3D character stage (120Hz single-canvas GPU render, 360° swipe orbit, audio-synced choreography)
            FullScreenAniCompanion(
                mood = mood,
                isSpeaking = isSpeakingVisual,
                isTtsSpeaking = isTtsSpeaking,
                ttsWordPulseTick = ttsWordPulseTick,
                poseOverride = poseOverride,
                autoReaction = replyReaction,
                sampleVoiceSync = { t -> voicePlayer.sampleLiveSync(t) },
                onPoseResetAuto = {
                    if (poseOverride != CompanionPoseOverride.AUTO) {
                        poseOverride = CompanionPoseOverride.AUTO
                    }
                },
                onTapCombo = { combo ->
                    val line = when (combo % 4) {
                        1 -> AhaVoiceLine.TEASE
                        2 -> AhaVoiceLine.CHEER
                        3 -> AhaVoiceLine.SHY
                        else -> AhaVoiceLine.GASP
                    }
                    playVoiceClip(line)
                },
                onTapCompanion = {
                    if (poseOverride != CompanionPoseOverride.AUTO) {
                        poseOverride = CompanionPoseOverride.AUTO
                    }
                    onTapCompanion()
                },
                modifier = Modifier.fillMaxSize()
            )

            // 2. Unified Foreground Overlay Column: Top Bar -> Flexible Stage/Sheet -> Always-Accessible Bottom Composer
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Overlay Bar (= menu left, X close right)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // Left "=" chat & menu trigger
                    Surface(
                        onClick = { showChatSheet = !showChatSheet },
                        shape = CircleShape,
                        color = Color(0xFF120C22).copy(alpha = 0.44f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_open_sheet_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Mở lịch sử trò chuyện và gợi ý",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Right Close X button
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color(0xFF1E1730).copy(alpha = 0.62f),
                        border = BorderStroke(1.dp, GlassPillBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng trợ lý ảo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Middle Flexible Region: either transparent stage + subtitle OR Frosted Glass Chat Sheet
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Floating translucent subtitle bubble (only when full chat sheet is closed)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !showChatSheet && (uiState is AssistantUiState.Loading || !liveSubtitleText.isNullOrBlank()),
                        enter = fadeIn(tween(220)) + slideInVertically { it / 3 },
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            onClick = { showChatSheet = true },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF140D26).copy(alpha = 0.68f),
                            border = BorderStroke(
                                1.dp,
                                if (uiState is AssistantUiState.Error) RoseAlert.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assistant_subtitle_card")
                        ) {
                            if (uiState is AssistantUiState.Loading) {
                                ThinkingInlineRow()
                            } else if (!liveSubtitleText.isNullOrBlank()) {
                                val formatted = remember(liveSubtitleText) { parseRichMessage(liveSubtitleText) }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = formatted,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (uiState is AssistantUiState.Error) Color(0xFFFDA4AF) else Color.White.copy(alpha = 0.95f),
                                        lineHeight = 20.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = when {
                                                uiState is AssistantUiState.Streaming -> "Đang trả lời..."
                                                isTtsSpeaking -> "Đang nói..."
                                                else -> "Chạm để xem toàn bộ trò chuyện"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AccentViolet.copy(alpha = 0.85f)
                                        )
                                        if (uiState is AssistantUiState.Error) {
                                            Text(
                                                text = "Thử lại",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AccentPink,
                                                modifier = Modifier.clickable { onRetry() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Slide-up Frosted Glass Sheet docked cleanly ABOVE the bottom composer bar!
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showChatSheet,
                        enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .fillMaxHeight(0.96f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFF130D24).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("assistant_chat_sheet")
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                        // Sheet Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_baymaxie_avatar,
                                contentDescription = "Ảnh đại diện Aeon•Aha",
                                placeholder = avatarPreview,
                                error = avatarPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, AccentPink.copy(alpha = 0.65f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Aeon•Aha",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Lịch trình • Học tập • Sáng tạo • Giọng nói",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentViolet.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (messages.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        stopAllActivity()
                                        onClearChat()
                                    },
                                    modifier = Modifier.testTag("assistant_clear_button")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteSweep,
                                        contentDescription = "Xóa cuộc trò chuyện",
                                        tint = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                            IconButton(onClick = { showChatSheet = false }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Ẩn bảng trò chuyện",
                                    tint = Color.White
                                )
                            }
                        }

                        // Live Expression / Pose Switcher Strip so user can test every pose anytime
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            CompanionPoseOverride.entries.forEach { pose ->
                                val selected = pose == poseOverride
                                Surface(
                                    onClick = {
                                        poseOverride = pose
                                        val poseVoice = when (pose) {
                                            CompanionPoseOverride.AUTO -> null
                                            CompanionPoseOverride.IDLE, CompanionPoseOverride.IDLE_HIP -> AhaVoiceLine.TEASE
                                            CompanionPoseOverride.IDLE_HAIR, CompanionPoseOverride.IDLE_CLASP -> AhaVoiceLine.SOFT
                                            CompanionPoseOverride.HAPPY -> AhaVoiceLine.REWARD
                                            CompanionPoseOverride.CHEER -> AhaVoiceLine.CHEER
                                            CompanionPoseOverride.SHY -> AhaVoiceLine.SHY
                                            CompanionPoseOverride.BLUSH -> AhaVoiceLine.GASP
                                            CompanionPoseOverride.THINKING -> AhaVoiceLine.SOFT
                                            CompanionPoseOverride.TALKING -> AhaVoiceLine.STORY
                                        }
                                        if (poseVoice != null) {
                                            playVoiceClip(poseVoice, force = true)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (selected) AccentPink.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.10f),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = pose.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color(0xFF1A102B) else Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Aeon•Aha Soundpack Audition Chips
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Giọng nói Aeon•Aha",
                                tint = AccentViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            AhaVoiceLine.entries.forEach { line ->
                                val isPlaying = activeVoiceLine == line && isVoiceClipPlaying
                                Surface(
                                    onClick = {
                                        if (isPlaying) {
                                            voicePlayer.stop()
                                        } else {
                                            poseOverride = CompanionPoseOverride.AUTO
                                            playVoiceClip(line, force = true)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (isPlaying) AccentViolet else Color(0xFF281D3E).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, AccentViolet.copy(alpha = if (isPlaying) 0.9f else 0.3f)),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = line.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isPlaying) Color(0xFF140D26) else Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                        // Full Chat History List
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (messages.isEmpty() && !isBusy) {
                                item(key = "welcome") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                                    ) {
                                        Text(
                                            text = "Xin chào khán giả VIP! Hôm nay Aha trực sân khấu hài kiêm nhắc lịch cho cậu nè — chọn gợi ý nhanh, gửi ảnh hoặc bật mic tung hứng với tớ nhé! (ba-dum-tss!)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            lineHeight = 19.sp,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }

                            items(messages, key = { it.id }) { msg ->
                                DarkChatBubble(
                                    message = msg,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(msg.text))
                                        onCopied()
                                    },
                                    onRetry = if (msg.isError) onRetry else null
                                )
                            }

                            if (uiState is AssistantUiState.Loading) {
                                item(key = "loading_row") {
                                    ThinkingInlineRow()
                                }
                            } else if (uiState is AssistantUiState.Streaming) {
                                item(key = "streaming_row") {
                                    DarkChatBubble(
                                        message = AssistantMessage(isUser = false, text = uiState.text),
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(uiState.text))
                                            onCopied()
                                        },
                                        onRetry = null
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                        // 4 Topic Tabs
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            AssistantTopic.entries.forEach { topic ->
                                val active = topic == activeTopic
                                Surface(
                                    onClick = { activeTopic = topic },
                                    shape = CircleShape,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.10f),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = topic.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color(0xFF140D26) else Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Quick Prompt Chips for Active Topic
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        ) {
                            topicPrompts.forEach { (label, prompt) ->
                                TopicPromptsStrip@ run {
                                    // Keep sheet open when user taps a prompt so they see Aeon•Aha's reply live
                                    Surface(
                                        onClick = {
                                            if (!isBusy) {
                                                poseOverride = CompanionPoseOverride.AUTO
                                                onSendMessage(prompt)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF2B1E44).copy(alpha = 0.88f),
                                        border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.35f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                            }
                        }
                    }
                }

                // Always-Accessible Bottom Companion Control Area (never hidden by Chat Sheet or Nav Bar!)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // In-app live voice listening banner
                    androidx.compose.animation.AnimatedVisibility(visible = isListeningInApp) {
                        Surface(
                            onClick = { launchVoiceInput() },
                            shape = RoundedCornerShape(14.dp),
                            color = RoseAlert.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, AccentPink.copy(alpha = 0.65f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = AccentPink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Đang nghe cậu nói... (Chạm để dừng)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Attached image preview chip
                    androidx.compose.animation.AnimatedVisibility(visible = attachedImageUri != null) {
                        attachedImageUri?.let { uri ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = GlassDarkFill,
                                border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Ảnh đính kèm",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(
                                        text = "Đã đính kèm ảnh",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    IconButton(
                                        onClick = onClearImage,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Gỡ ảnh đính kèm",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Row 1: 4 sleek rounded glass action pills (ALWAYS visible & clickable)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 1. Photo Q&A
                        GlassActionPill(
                            onClick = {
                                if (!isBusy) {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            fillColor = if (attachedImageUri != null) GlassRoseHighlight else GlassDarkFill,
                            borderColor = if (attachedImageUri != null) AccentPink.copy(alpha = 0.65f) else GlassPillBorder,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("assistant_attach_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Gửi ảnh hỏi Aeon•Aha",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 2. Speaker Voice & TTS Toggle
                        GlassActionPill(
                            onClick = {
                                val next = !ttsEnabled
                                ttsEnabled = next
                                if (!next) {
                                    runCatching { ttsInstance?.stop() }
                                    voicePlayer.stop()
                                    isTtsSpeaking = false
                                    isVoiceClipPlaying = false
                                    activeVoiceLine = null
                                } else {
                                    playVoiceClip(AhaVoiceLine.TEASE, force = true)
                                }
                            },
                            fillColor = if (ttsEnabled) Color(0xFF3A2854).copy(alpha = 0.78f) else GlassDarkFill,
                            borderColor = if (ttsEnabled) AccentViolet.copy(alpha = 0.52f) else GlassPillBorder,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("assistant_tts_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (ttsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (ttsEnabled) "Tắt giọng nói" else "Bật giọng nói",
                                tint = if (ttsEnabled) Color.White else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 3. Mic Voice Input
                        GlassActionPill(
                            onClick = { launchVoiceInput() },
                            fillColor = if (isListeningInApp) Color(0xFFBE185D).copy(alpha = 0.88f) else GlassRoseHighlight,
                            borderColor = if (isListeningInApp) Color.White.copy(alpha = 0.75f) else Color(0xFFFBCFE8).copy(alpha = 0.42f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("assistant_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListeningInApp) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isListeningInApp) "Dừng nghe giọng nói" else "Nói chuyện bằng giọng nói",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 4. Full Chat History, Topic Prompts & Pose Sheet
                        Box(modifier = Modifier.weight(1f)) {
                            GlassActionPill(
                                onClick = { showChatSheet = !showChatSheet },
                                fillColor = if (showChatSheet) Color(0xFF4C336E).copy(alpha = 0.85f) else GlassDarkFill,
                                borderColor = if (showChatSheet) AccentPink.copy(alpha = 0.55f) else GlassPillBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assistant_chat_sheet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChatBubbleOutline,
                                    contentDescription = "Lịch sử chat, chủ đề và biểu cảm",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (messages.isNotEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 2.dp, end = 4.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Text(
                                        text = messages.size.coerceAtMost(99).toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1A102B)
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Translucent glass "Hỏi gì cũng được..." input + bright white Send/Stop pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF281C3B).copy(alpha = 0.78f),
                                            Color(0xFF5D3A4F).copy(alpha = 0.68f)
                                        )
                                    )
                                )
                                .border(1.dp, GlassPillBorder, RoundedCornerShape(999.dp))
                                .clickable { inputFocusRequester.requestFocus() }
                                .padding(horizontal = 18.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = if (isListeningInApp) "Đang nghe..." else "Hỏi gì cũng được...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.56f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(AccentPink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitInput() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(inputFocusRequester)
                                    .testTag("assistant_input_field")
                            )
                        }

                        val showStop = isBusy || isTtsSpeaking || isVoiceClipPlaying
                        val canSend = inputText.isNotBlank() || attachedImageUri != null
                        Surface(
                            onClick = {
                                if (showStop) {
                                    stopAllActivity()
                                } else if (canSend) {
                                    submitInput()
                                } else if (showChatSheet) {
                                    inputFocusRequester.requestFocus()
                                } else {
                                    showChatSheet = true
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (showStop || canSend) Color.White else Color.White.copy(alpha = 0.90f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .height(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag(if (showStop) "assistant_stop_button" else "assistant_send_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Icon(
                                    imageVector = if (showStop) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                                    contentDescription = if (showStop) "Dừng" else "Gửi",
                                    tint = Color(0xFF140D26),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        showStop -> "Dừng"
                                        canSend -> "Gửi"
                                        showChatSheet -> "Nhập"
                                        else -> "Gợi ý"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF140D26),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassActionPill(
    onClick: () -> Unit,
    fillColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = fillColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(54.dp)
            .minimumInteractiveComponentSize()
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun DarkChatBubble(
    message: AssistantMessage,
    onCopy: () -> Unit,
    onRetry: (() -> Unit)?
) {
    val isUser = message.isUser
    val isError = message.isError
    val bubbleColor = when {
        isUser -> Color(0xFF6D4AFF).copy(alpha = 0.88f)
        isError -> RoseAlert.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 18.dp
    )
    val formattedText = remember(message.text, isUser) {
        if (isUser) AnnotatedString(message.text) else parseRichMessage(message.text)
    }

    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!isUser) {
            AsyncImage(
                model = R.drawable.img_baymaxie_avatar,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(end = 6.dp, bottom = 24.dp)
                    .size(26.dp)
                    .clip(CircleShape)
            )
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Surface(
                shape = shape,
                color = bubbleColor,
                border = if (isError) BorderStroke(1.dp, RoseAlert.copy(alpha = 0.45f)) else null
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    if (!message.imageUriString.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(message.imageUriString),
                            contentDescription = "Ảnh đã gửi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        text = formattedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) Color(0xFFFDA4AF) else Color.White,
                        lineHeight = 20.sp
                    )
                }
            }
            if (!isUser) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isError && onRetry != null) {
                        TextButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("assistant_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = AccentPink)
                            Spacer(Modifier.width(4.dp))
                            Text("Thử lại", style = MaterialTheme.typography.labelSmall, color = AccentPink)
                        }
                    } else {
                        TextButton(
                            onClick = onCopy,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White.copy(alpha = 0.7f))
                            Spacer(Modifier.width(4.dp))
                            Text("Chép", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingInlineRow() {
    val transition = rememberInfiniteTransition(label = "ani_thinking_dots")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "ani_thinking_alpha"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .alpha(alpha)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(EmeraldSuccess))
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(AmberReward))
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(AccentPink))
        Spacer(Modifier.width(4.dp))
        Text(
            text = "Aeon•Aha đang suy nghĩ...",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}
