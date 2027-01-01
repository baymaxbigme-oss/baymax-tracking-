package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantScheduleContext
import com.example.ai.BaymaxieAssistantClient
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.max

private const val TAG = "AssistantViewModel"
private const val MAX_HISTORY_TURNS = 32
private const val MAX_IMAGE_DIM_PX = 1024

enum class BaymaxieMood {
    IDLE,
    THINKING,
    HAPPY
}

@Immutable
data class AssistantMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val imageUriString: String? = null,
    val isError: Boolean = false
)

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Streaming(val text: String) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val client = BaymaxieAssistantClient(application)
    private val geminiHistory = mutableListOf<Content>()
    private var activeJob: Job? = null
    private var moodResetJob: Job? = null

    private val _messages = MutableStateFlow<List<AssistantMessage>>(emptyList())
    val messages: StateFlow<List<AssistantMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _mood = MutableStateFlow(BaymaxieMood.IDLE)
    val mood: StateFlow<BaymaxieMood> = _mood.asStateFlow()

    private val _attachedImageUri = MutableStateFlow<Uri?>(null)
    val attachedImageUri: StateFlow<Uri?> = _attachedImageUri.asStateFlow()

    private var lastFailedPrompt: String? = null
    private var lastFailedContext: AssistantScheduleContext? = null
    private var lastFailedImageUri: Uri? = null
    private var lastStreamedPartial: String = ""
    private var lastActivePrompt: String? = null
    private var lastActiveImageUri: Uri? = null

    fun setAttachedImage(uri: Uri?) {
        _attachedImageUri.value = uri
        if (uri != null) {
            triggerTempHappy(2400L)
        }
    }

    fun clearAttachedImage() {
        _attachedImageUri.value = null
    }

    fun onCompanionTapped() {
        if (_uiState.value !is AssistantUiState.Loading) {
            triggerTempHappy(2800L)
        }
    }

    private fun triggerTempHappy(durationMs: Long) {
        moodResetJob?.cancel()
        _mood.value = BaymaxieMood.HAPPY
        moodResetJob = viewModelScope.launch {
            delay(durationMs)
            if (_uiState.value is AssistantUiState.Idle) {
                _mood.value = BaymaxieMood.IDLE
            }
        }
    }

    private suspend fun decodeScaledBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_IMAGE_DIM_PX * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@withContext null
            val currentMax = max(decoded.width, decoded.height)
            if (currentMax > MAX_IMAGE_DIM_PX && currentMax > 0) {
                val scale = MAX_IMAGE_DIM_PX.toFloat() / currentMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode attached image", e)
            null
        }
    }

    fun sendMessage(
        rawPrompt: String,
        scheduleContext: AssistantScheduleContext,
        overrideImageUri: Uri? = _attachedImageUri.value
    ) {
        val imageUri = overrideImageUri
        val prompt = rawPrompt.trim().ifEmpty {
            if (imageUri != null) "Hãy xem ảnh này và giải thích / hỗ trợ giúp tớ nhé!" else ""
        }
        if (prompt.isEmpty()) return
        if (_uiState.value is AssistantUiState.Loading || _uiState.value is AssistantUiState.Streaming) return

        lastFailedPrompt = null
        lastFailedContext = null
        lastFailedImageUri = null
        _attachedImageUri.value = null

        _messages.update {
            it + AssistantMessage(
                isUser = true,
                text = prompt,
                imageUriString = imageUri?.toString()
            )
        }
        _uiState.value = AssistantUiState.Loading
        moodResetJob?.cancel()
        _mood.value = BaymaxieMood.THINKING

        val historySnapshot = geminiHistory.takeLast(MAX_HISTORY_TURNS * 2).toList()

        activeJob = viewModelScope.launch {
            var decodedBitmap: Bitmap? = null
            try {
                if (imageUri != null) {
                    decodedBitmap = decodeScaledBitmap(imageUri)
                    if (decodedBitmap == null) {
                        val msg = "Oopsie~ Tớ không đọc được ảnh này rồi. Cậu thử chọn lại ảnh khác nhé!"
                        _messages.update { it + AssistantMessage(isUser = false, text = msg, isError = true) }
                        _uiState.value = AssistantUiState.Error(msg)
                        _mood.value = BaymaxieMood.IDLE
                        return@launch
                    }
                }

                lastStreamedPartial = ""
                lastActivePrompt = prompt
                lastActiveImageUri = imageUri
                var firstChunkSeen = false
                val reply = client.streamReply(
                    history = historySnapshot,
                    userMessage = prompt,
                    scheduleContext = scheduleContext,
                    attachedImage = decodedBitmap,
                    onChunk = { partial ->
                        lastStreamedPartial = partial
                        if (!firstChunkSeen) {
                            firstChunkSeen = true
                            _mood.value = BaymaxieMood.HAPPY
                        }
                        _uiState.value = AssistantUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    val userHistoryText = if (imageUri != null) "[Cậu ấy gửi kèm 1 ảnh] $prompt" else prompt
                    geminiHistory.add(content("user") { text(userHistoryText) })
                    geminiHistory.add(content("model") { text(reply) })
                    if (geminiHistory.size > MAX_HISTORY_TURNS * 2) {
                        val dropCount = geminiHistory.size - MAX_HISTORY_TURNS * 2
                        repeat(dropCount) { geminiHistory.removeAt(0) }
                    }
                    _messages.update { it + AssistantMessage(isUser = false, text = reply) }
                    _uiState.value = AssistantUiState.Idle
                    triggerTempHappy(3500L)
                } else {
                    val msg = "Aeon•Aha chưa nhận được nội dung phản hồi. Cậu thử hỏi lại nhé!"
                    lastFailedPrompt = prompt
                    lastFailedContext = scheduleContext
                    lastFailedImageUri = imageUri
                    _messages.update { it + AssistantMessage(isUser = false, text = msg, isError = true) }
                    _uiState.value = AssistantUiState.Error(msg)
                    _mood.value = BaymaxieMood.IDLE
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant reply timed out after fallback", e)
                val msg = "Kết nối tới Aeon•Aha bị quá thời gian rồi. Cậu kiểm tra mạng rồi thử lại nhé~"
                lastFailedPrompt = prompt
                lastFailedContext = scheduleContext
                lastFailedImageUri = imageUri
                _messages.update { it + AssistantMessage(isUser = false, text = msg, isError = true) }
                _uiState.value = AssistantUiState.Error(msg)
                _mood.value = BaymaxieMood.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant request failed", e)
                val rawDetail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Không thể kết nối tới dịch vụ AI."
                val lower = rawDetail.lowercase()
                val msg = when {
                    "default firebaseapp is not initialized" in lower ->
                        com.example.ai.diagnoseFirebaseConfigFailure(getApplication())
                    "app check" in lower || "403" in lower && "placeholder" in lower ->
                        "Xác thực bảo mật App Check bị từ chối. Nếu bạn đang cài bản Debug APK, hãy chuyển sang tải bản Release APK từ AI Studio (Settings → Build APK Release) để trò chuyện bình thường trên điện thoại nhé!"
                    else -> "Naniii?! Tớ gặp trục trặc rồi: $rawDetail"
                }
                lastFailedPrompt = prompt
                lastFailedContext = scheduleContext
                lastFailedImageUri = imageUri
                _messages.update { it + AssistantMessage(isUser = false, text = msg, isError = true) }
                _uiState.value = AssistantUiState.Error(msg)
                _mood.value = BaymaxieMood.IDLE
            } finally {
                lastStreamedPartial = ""
                lastActivePrompt = null
                lastActiveImageUri = null
                decodedBitmap?.recycle()
            }
        }
    }

    fun stopGeneration() {
        val job = activeJob
        val partial = lastStreamedPartial.trim()
        val prompt = lastActivePrompt
        val hadImage = lastActiveImageUri != null
        activeJob = null
        job?.cancel()
        lastStreamedPartial = ""
        lastActivePrompt = null
        lastActiveImageUri = null
        if (partial.isNotEmpty()) {
            _messages.update { it + AssistantMessage(isUser = false, text = partial) }
            if (!prompt.isNullOrBlank()) {
                val userHistoryText = if (hadImage) "[Cậu ấy gửi kèm 1 ảnh] $prompt" else prompt
                geminiHistory.add(content("user") { text(userHistoryText) })
                geminiHistory.add(content("model") { text(partial) })
            }
        }
        if (_uiState.value !is AssistantUiState.Idle) {
            _uiState.value = AssistantUiState.Idle
        }
        _mood.value = BaymaxieMood.IDLE
    }

    fun retryLast() {
        val prompt = lastFailedPrompt ?: return
        val ctx = lastFailedContext ?: return
        val img = lastFailedImageUri
        _messages.update { list ->
            val trimmed = list.dropLastWhile { it.isError }
            if (trimmed.lastOrNull()?.isUser == true && trimmed.lastOrNull()?.text == prompt) {
                trimmed.dropLast(1)
            } else trimmed
        }
        sendMessage(prompt, ctx, overrideImageUri = img)
    }

    fun clearChat() {
        activeJob?.cancel()
        activeJob = null
        moodResetJob?.cancel()
        geminiHistory.clear()
        lastFailedPrompt = null
        lastFailedContext = null
        lastFailedImageUri = null
        _attachedImageUri.value = null
        _messages.value = emptyList()
        _uiState.value = AssistantUiState.Idle
        _mood.value = BaymaxieMood.IDLE
    }
}
