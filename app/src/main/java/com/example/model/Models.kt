package com.example.model

import androidx.compose.runtime.Immutable

enum class TaskCategory(val label: String) {
    WORK("Công việc"),
    STUDY("Học tập"),
    HEALTH("Sức khỏe"),
    PERSONAL("Cá nhân");

    companion object {
        fun fromLabel(value: String): TaskCategory =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
                ?: WORK
    }
}

enum class TaskPriority(val key: String, val label: String, val badgeText: String) {
    HIGH("high", "Cao", "🔥 Cao"),
    MEDIUM("medium", "Trung bình", "⚡ TB"),
    LOW("low", "Nhẹ", "🌿 Nhẹ");

    companion object {
        fun fromKey(value: String): TaskPriority =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) }
                ?: MEDIUM
    }
}

enum class ThemePreset(val key: String, val displayName: String, val defaultAccentHex: Long) {
    CLEAN("clean", "Sáng tối giản", 0xFF4F46E5),
    AURORA("aurora", "Cực quang", 0xFF6366F1),
    SUNSET("sunset", "Hoàng hôn ấm", 0xFFEA580C),
    FOREST("forest", "Xanh dịu mắt", 0xFF059669),
    MIDNIGHT("midnight", "Nền tối hiện đại", 0xFF818CF8);

    companion object {
        fun fromKey(value: String): ThemePreset =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: AURORA
    }
}

enum class SurfaceMode(val key: String, val label: String) {
    AUTO("auto", "Tự động"),
    LIGHT("light", "☀️ Sáng"),
    DARK("dark", "🌙 Tối");

    companion object {
        fun fromKey(value: String): SurfaceMode =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: AUTO
    }
}

enum class AmbientType(val key: String, val label: String) {
    BROWN("brown", "🌧️ Tiếng mưa êm (Brown noise)"),
    PINK("pink", "🌊 Sóng biển dịu (Pink noise)"),
    CAFE("cafe", "☕ Không gian tĩnh (Soft noise)"),
    BINAURAL("binaural", "🧠 Sóng Alpha tập trung (10Hz)");

    companion object {
        fun fromKey(value: String): AmbientType =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: BROWN
    }
}

enum class MainTab(val label: String) {
    SCHEDULE("Lịch trình"),
    PROGRESS("Tiến độ"),
    REWARDS("Thưởng"),
    WORKFLOW("Quy trình")
}

enum class ScheduleViewMode { DAY, WEEK_GRID }
enum class AppLayoutMode { MOBILE, DESKTOP }
enum class ChartMode { DAYS, WEEKS, CATEGORIES }
enum class TaskStatusFilter { ALL, PENDING, DONE }
enum class WrappedPeriodMode { MONTH, HALF_YEAR }

@Immutable
data class TaskStep(
    val id: String,
    val taskId: String,
    val title: String,
    val done: Boolean,
    val sortOrder: Int
)

@Immutable
data class ScheduleTask(
    val id: String,
    val week: Int,
    val day: Int, // 0 = T2 .. 6 = CN
    val start: String,
    val end: String,
    val title: String,
    val category: TaskCategory,
    val priority: TaskPriority,
    val points: Int,
    val sortOrder: Int,
    val done: Boolean,
    val madeUp: Boolean = false,
    val steps: List<TaskStep> = emptyList()
)

@Immutable
data class Milestone(
    val id: String,
    val percent: Int,
    val emoji: String,
    val customImagePath: String = "",
    val title: String,
    val desc: String,
    val bonusTip: String
)

@Immutable
data class CustomReward(
    val id: String,
    val emoji: String,
    val customImagePath: String = "",
    val title: String,
    val desc: String,
    val cost: Int,
    val redeemedCount: Int = 0
)

@Immutable
data class SavedPlaylist(
    val id: String,
    val name: String,
    val url: String
)

@Immutable
data class ProfileSecurity(
    val enabled: Boolean = false,
    val salt: String = "",
    val hash: String = "",
    val lockOnLoad: Boolean = false
)

@Immutable
data class ThemeSettings(
    val preset: ThemePreset = ThemePreset.AURORA,
    val customImagePath: String = "",
    val useBundledWallpaper: Boolean = true,
    val overlayPercent: Int = 20,
    val appIconEmoji: String = "📅",
    val appIconImagePath: String = "",
    val useBundledAppIcon: Boolean = true,
    val accentColorHex: Long? = null,
    val customBgColorHex: Long? = null,
    val customCardColorHex: Long? = null,
    val surfaceMode: SurfaceMode = SurfaceMode.AUTO,
    val cardOpacityPercent: Int = 90,
    val cardRadiusDp: Int = 16,
    val autoDarkFromImage: Boolean = false
)

@Immutable
data class AchievementBadge(
    val emoji: String,
    val name: String,
    val unlocked: Boolean
)

@Immutable
data class WrappedStats(
    val periodLabel: String,
    val totalTasks: Int,
    val doneTasks: Int,
    val completionRate: Int,
    val pointsEarned: Int,
    val madeUpCount: Int,
    val redeemedTotal: Int,
    val focusSessions: Int,
    val topCategoryText: String,
    val titleBadge: String,
    val highlight: String
)

@Immutable
data class ToastMessage(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val isReward: Boolean = false,
    val isError: Boolean = false
)
