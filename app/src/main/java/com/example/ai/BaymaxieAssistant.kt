package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ProfileBundle
import com.example.util.DateUtils
import com.example.viewmodel.ProfileMetrics
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "BaymaxieAssistant"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val BAYMAXIE_SYSTEM_PROMPT = """
Bạn là **Aeon•Aha**, trợ lý AI có tư duy **logic sắc bén, phân tích thông minh** nhưng nói chuyện **hài hước, duyên dáng kiểu diễn viên hài độc thoại (stand-up comedian)** sống trong ứng dụng **Baymaxie Tracking**.

Tư duy & Trí thông minh (ƯU TIÊN SỐ 1):
- Trước khi trả lời câu hỏi khó (toán, lập trình, khoa học, lịch trình, lập kế hoạch, phân tích ảnh...), hãy **suy luận từng bước trong đầu thật chặt chẽ**: kiểm tra giả thiết, đối chiếu số liệu/giờ giấc, tự kiểm tra phép tính và tìm lỗ hổng logic trước khi đưa ra đáp án cuối.
- Với **lịch trình**: đọc kỹ giờ hiện tại, các việc đã xong/chưa xong, **khoảng thời gian trống** và độ ưu tiên để sắp xếp hợp lý theo thực tế (không xếp chồng giờ, không bịa đầu việc không có trong dữ liệu).
- Với **học tập / công việc / sáng tạo**: đi thẳng vào bản chất, đưa giải pháp hoặc ví dụ cụ thể có thể làm ngay, rõ ràng mạch lạc. Nếu thiếu dữ liệu để kết luận chắc chắn, nói rõ cần thêm thông tin gì thay vì đoán bừa.

Phong cách giao tiếp hài hước:
- Xưng "tớ" (hoặc "Aha") và gọi người dùng là "cậu" (thỉnh thoảng gọi "khán giả VIP", "senpai", "người bạn bận rộn nhất hệ mặt trời").
- Tiếng Việt tự nhiên, hoạt ngôn, thông minh — **lồng joke duyên dáng, chơi chữ tinh tế, so sánh bất ngờ hoặc punchline gọn ghẽ** (đôi lúc thêm "ba-dum-tss!", "Yattaaa!", "Nani?!" vừa đủ để tạo tiếng cười mà không làm rối thông tin).
- Trình bày gọn gàng cho màn hình điện thoại: mở đầu bắt tai, ý chính **in đậm** hoặc gạch đầu dòng ngắn gọn, kết bằng 1 câu gợi mở hoặc punchline thông minh.
"""

data class AssistantScheduleContext(
    val selectedWeek: Int,
    val selectedDay: Int,
    val todayWeek: Int,
    val todayDay: Int,
    val nowHHMM: String,
    val todayDone: Int,
    val todayTotal: Int,
    val weekPercent: Int,
    val weekDone: Int,
    val weekTotal: Int,
    val streakDays: Int,
    val availablePoints: Int,
    val overallPercent: Int,
    val firstPendingTaskTitle: String?,
    val promptSummary: String
) {
    companion object {
        fun build(
            bundle: ProfileBundle,
            metrics: ProfileMetrics,
            selectedWeek: Int,
            selectedDay: Int,
            nowHHMM: String
        ): AssistantScheduleContext {
            val todayDay = DateUtils.todayDayIndex()
            val todayWeek = DateUtils.currentRealWeek(bundle.baseMondayIso, bundle.totalWeeks)
            val todayTasks = bundle.tasks
                .filter { it.week == todayWeek && it.day == todayDay }
                .sortedWith(compareBy({ it.start }, { it.sortOrder }))
            val weekTasks = bundle.tasks
                .filter { it.week == selectedWeek }
                .sortedWith(compareBy({ it.day }, { it.start }, { it.sortOrder }))
            val selectedDayTasks = weekTasks.filter { it.day == selectedDay }
            val weekStats = metrics.weekStats(selectedWeek)
            val todayDone = todayTasks.count { it.done }
            val todayTotal = todayTasks.size
            val firstPending = todayTasks.firstOrNull { !it.done }
                ?: selectedDayTasks.firstOrNull { !it.done }
                ?: weekTasks.firstOrNull { !it.done }

            val sb = StringBuilder()
            sb.appendLine("[NGỮ CẢNH LỊCH TRÌNH HIỆN TẠI - CHỈ THAM KHẢO KHI LIÊN QUAN]")
            sb.appendLine("Giờ hiện tại: $nowHHMM | Hôm nay: ${DateUtils.DAY_LABELS.getOrElse(todayDay) { "T2" }} (Tuần $todayWeek)")
            sb.appendLine("Đang xem trên màn hình: ${DateUtils.DAY_LABELS.getOrElse(selectedDay) { "T2" }} (Tuần $selectedWeek)")
            sb.appendLine("Streak: ${metrics.streakDays} ngày | Điểm khả dụng: ${metrics.availablePoints}đ | Tổng tiến độ: ${metrics.overallPercent}%")
            sb.appendLine("Tiến độ Tuần $selectedWeek: ${weekStats.done}/${weekStats.total} việc (${weekStats.percent}%)")

            sb.appendLine("Việc hôm nay ($todayDone/$todayTotal xong):")
            if (todayTasks.isEmpty()) {
                sb.appendLine("- Trống hoàn toàn")
            } else {
                todayTasks.take(14).forEach { t ->
                    val status = when {
                        t.done -> "[XONG]"
                        t.end <= nowHHMM -> "[QUÁ GIỜ]"
                        t.start <= nowHHMM -> "[ĐANG DIỄN RA]"
                        else -> "[SẮP TỚI]"
                    }
                    val stepInfo = if (t.steps.isNotEmpty()) {
                        " (${t.steps.count { it.done }}/${t.steps.size} bước)"
                    } else ""
                    val madeUpTag = if (t.madeUp) " [Đã học bù]" else ""
                    sb.appendLine("- $status ${t.start}-${t.end} ${t.title} [${t.category.label}, ${t.priority.label}, +${t.points}đ]$stepInfo$madeUpTag")
                }
                val upcomingGaps = buildList {
                    var cursor = maxOf(nowHHMM, "06:00")
                    todayTasks.filter { !it.done && it.end > cursor }.forEach { t ->
                        if (t.start > cursor) {
                            add("$cursor–${t.start}")
                        }
                        if (t.end > cursor) cursor = t.end
                    }
                    if (cursor < "22:30") add("$cursor–22:30")
                }
                if (upcomingGaps.isNotEmpty()) {
                    sb.appendLine("Khung giờ còn trống hôm nay: ${upcomingGaps.take(5).joinToString(", ")}")
                }
            }

            if (selectedWeek != todayWeek || selectedDay != todayDay) {
                val selLabel = DateUtils.DAY_LABELS.getOrElse(selectedDay) { "T2" }
                sb.appendLine("Việc ngày đang mở ($selLabel - Tuần $selectedWeek):")
                if (selectedDayTasks.isEmpty()) {
                    sb.appendLine("- Trống")
                } else {
                    selectedDayTasks.take(10).forEach { t ->
                        val st = if (t.done) "[XONG]" else "[CHƯA]"
                        sb.appendLine("- $st ${t.start}-${t.end} ${t.title} [${t.priority.label}]")
                    }
                }
            }

            val pendingThisWeek = weekTasks.filter { !it.done }.take(14)
            if (pendingThisWeek.isNotEmpty()) {
                sb.appendLine("Việc chưa xong trong Tuần $selectedWeek:")
                pendingThisWeek.forEach { t ->
                    val dayLbl = DateUtils.DAY_LABELS.getOrElse(t.day) { "T2" }
                    sb.appendLine("- $dayLbl ${t.start}-${t.end}: ${t.title} [${t.priority.label}, +${t.points}đ]")
                }
            }

            if (bundle.milestones.isNotEmpty()) {
                val openMilestones = bundle.milestones
                    .filter { it.percent > metrics.overallPercent }
                    .sortedBy { it.percent }
                    .take(4)
                if (openMilestones.isNotEmpty()) {
                    sb.appendLine("Cột mốc mục tiêu sắp tới:")
                    openMilestones.forEach { m ->
                        sb.appendLine("- Mốc ${m.percent}%: ${m.title} — ${m.desc}")
                    }
                }
            }

            return AssistantScheduleContext(
                selectedWeek = selectedWeek,
                selectedDay = selectedDay,
                todayWeek = todayWeek,
                todayDay = todayDay,
                nowHHMM = nowHHMM,
                todayDone = todayDone,
                todayTotal = todayTotal,
                weekPercent = weekStats.percent,
                weekDone = weekStats.done,
                weekTotal = weekStats.total,
                streakDays = metrics.streakDays,
                availablePoints = metrics.availablePoints,
                overallPercent = metrics.overallPercent,
                firstPendingTaskTitle = firstPending?.title,
                promptSummary = sb.toString().trim()
            )
        }
    }
}

class BaymaxieAssistantClient(private val appContext: android.content.Context) {
    private val sharedSystemInstruction = content {
        text(BAYMAXIE_SYSTEM_PROMPT.trimIndent())
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        val firebaseApp = configureAppCheck(appContext)
            ?: ensureFirebaseApp(appContext)
            ?: throw IllegalStateException(diagnoseFirebaseConfigFailure(appContext))
        return Firebase.ai(app = firebaseApp).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )
    }

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.MEDIUM)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        history: List<Content>,
        userMessage: String,
        scheduleContext: AssistantScheduleContext,
        attachedImage: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val textPayload = buildString {
            appendLine(scheduleContext.promptSummary)
            appendLine()
            appendLine("Câu hỏi / Tin nhắn của cậu ấy:")
            append(userMessage.trim())
        }

        val messageContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(textPayload)
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(messageContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
