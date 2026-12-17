package com.example.notifications

import kotlin.math.abs

/**
 * Bộ câu thoại thông báo dễ thương phong cách anime + tiếng Nhật nhẹ,
 * dùng thống nhất cho thông báo nền, ToastBanner, trạng thái tải/trống và báo lỗi.
 */
object AnimeCopy {
    const val COMPLETE_TITLE = "Sugoiii! Cậu làm tốt lắm đó!"
    const val LOADING_LABEL = "Chờ tớ một chút ne~"
    const val SUCCESS_TITLE = "Yattaaa! Thành công rồi!"
    const val FAIL_TITLE = "Ehhh?! Hình như có gì đó sai sai..."
    const val EMPTY_TITLE = "Ara ara~ Chưa có gì ở đây cả!"
    const val UPDATE_TITLE = "New update desu~! Có điều mới rồi nè!"

    private val reminderLines = listOf(
        "Đừng quên nhiệm vụ hôm nay nhaaa~",
        "Psst... Có việc đang chờ cậu đó!",
        "Một chút cố gắng nữa thôi! Ganbatte!",
        "Đến giờ hoạt động rồi đó!"
    )

    private val praiseLines = listOf(
        "Ehehe~ Tớ tự hào về cậu đó!",
        "Mission complete! Senpai thật đỉnh!",
        "Hôm nay cũng cùng nhau cố gắng nhé!",
        "Một ngày bình thường nhưng vẫn có những điều tuyệt vời đang chờ đón!"
    )

    private val errorTitles = listOf(
        "Naniii?! Có lỗi xảy ra rồi!",
        "Mouu~ Hình như tớ bị trục trặc mất rồi...",
        "Oopsie~ Thử lại một lần nữa nhé!",
        "Gomenasai~ Tớ chưa thể thực hiện yêu cầu này."
    )

    fun taskReminderHook(seed: Int, leadMinutes: Int): String {
        return if (leadMinutes <= 0) {
            if ((seed and 1) == 0) "Đến giờ hoạt động rồi đó!" else "Psst... Có việc đang chờ cậu đó!"
        } else {
            reminderLines[abs(seed) % reminderLines.size]
        }
    }

    fun praiseLine(seed: Int): String = praiseLines[abs(seed) % praiseLines.size]

    fun errorTitle(seed: Int): String = errorTitles[abs(seed) % errorTitles.size]
}
