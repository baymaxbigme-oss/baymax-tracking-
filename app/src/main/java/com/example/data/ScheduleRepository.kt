package com.example.data

import android.content.Context
import com.example.model.CustomReward
import com.example.model.Milestone
import com.example.model.ProfileSecurity
import com.example.model.SavedPlaylist
import com.example.model.ScheduleTask
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStep
import com.example.model.ThemeSettings
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray

class ScheduleRepository(
    private val context: Context,
    private val dao: ScheduleDao,
    private val prefs: PreferencesManager
) {
    val activeProfileEmail: Flow<String> = prefs.activeProfileEmail
    val savedEmails: Flow<List<String>> = dao.observeSavedEmails()

    suspend fun setActiveProfileEmail(email: String) {
        val clean = email.trim().lowercase()
        ensureProfileSeeded(clean)
        prefs.setActiveProfileEmail(clean)
    }

    suspend fun ensureProfileSeeded(email: String, carryOverFrom: ProfileBundle? = null) {
        val clean = email.trim().lowercase()
        val existing = dao.getProfileOnce(clean)
        if (existing != null) return

        if (carryOverFrom != null) {
            saveBundle(carryOverFrom.copy(email = clean, security = ProfileSecurity()))
            return
        }

        val nowMonday = DateUtils.toISODate(DateUtils.getMondayOfDate())
        val defaultTheme = BackupSyncManager.serializeThemeToJson(ThemeSettings()).toString()
        dao.upsertProfile(
            ProfileEntity(
                email = clean,
                totalWeeks = 4,
                baseMondayIso = nowMonday,
                spentPoints = 0,
                focusSessionsDone = 0,
                securityEnabled = false,
                securitySalt = "",
                securityHash = "",
                lockOnLoad = false,
                seenWrappedJson = "[]",
                themeJson = defaultTheme,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.upsertTasks(defaultTasks(clean))
        dao.upsertMilestones(defaultMilestones(clean))
        dao.upsertCustomRewards(defaultRewards(clean))
        dao.upsertSavedPlaylists(defaultPlaylists(clean))
    }

    fun observeBundle(email: String): Flow<ProfileBundle?> {
        val clean = email.trim().lowercase()
        return combine(
            dao.observeProfile(clean),
            dao.observeTasks(clean),
            dao.observeTaskSteps(clean),
            dao.observeMilestones(clean),
            dao.observeUnlockedMilestones(clean),
            dao.observeCustomRewards(clean),
            dao.observeSavedPlaylists(clean)
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val profile = values[0] as ProfileEntity? ?: return@combine null
            @Suppress("UNCHECKED_CAST")
            val tasks = values[1] as List<TaskEntity>
            @Suppress("UNCHECKED_CAST")
            val steps = values[2] as List<TaskStepEntity>
            @Suppress("UNCHECKED_CAST")
            val milestones = values[3] as List<MilestoneEntity>
            @Suppress("UNCHECKED_CAST")
            val unlocked = values[4] as List<UnlockedMilestoneEntity>
            @Suppress("UNCHECKED_CAST")
            val rewards = values[5] as List<CustomRewardEntity>
            @Suppress("UNCHECKED_CAST")
            val playlists = values[6] as List<SavedPlaylistEntity>

            val stepsByTask = steps.groupBy { it.taskId }
            val domainTasks = tasks.map { t ->
                ScheduleTask(
                    id = t.id,
                    week = t.week,
                    day = t.day,
                    start = t.startTime,
                    end = t.endTime,
                    title = t.title,
                    category = TaskCategory.fromLabel(t.category),
                    priority = TaskPriority.fromKey(t.priority),
                    points = t.points,
                    sortOrder = t.sortOrder,
                    done = t.done,
                    madeUp = t.madeUp,
                    steps = (stepsByTask[t.id] ?: emptyList()).sortedBy { it.sortOrder }.map { s ->
                        TaskStep(
                            id = s.id,
                            taskId = s.taskId,
                            title = s.title,
                            done = s.done,
                            sortOrder = s.sortOrder
                        )
                    }
                )
            }

            val seenList = mutableListOf<String>()
            try {
                val arr = JSONArray(profile.seenWrappedJson)
                for (i in 0 until arr.length()) seenList.add(arr.getString(i))
            } catch (_: Exception) {}

            val unlockedMap = unlocked.groupBy { it.week }.mapValues { entry -> entry.value.map { it.milestoneId } }

            ProfileBundle(
                email = profile.email,
                totalWeeks = profile.totalWeeks,
                baseMondayIso = profile.baseMondayIso,
                spentPoints = profile.spentPoints,
                focusSessionsDone = profile.focusSessionsDone,
                security = ProfileSecurity(
                    enabled = profile.securityEnabled,
                    salt = profile.securitySalt,
                    hash = profile.securityHash,
                    lockOnLoad = profile.lockOnLoad
                ),
                seenWrappedPeriods = seenList,
                theme = BackupSyncManager.parseThemeFromJson(context, profile.themeJson),
                tasks = domainTasks,
                milestones = milestones.map { m ->
                    Milestone(
                        id = m.id,
                        percent = m.percent,
                        emoji = m.emoji,
                        customImagePath = m.customImagePath,
                        title = m.title,
                        desc = m.desc,
                        bonusTip = m.bonusTip
                    )
                },
                unlockedMilestones = unlockedMap,
                customRewards = rewards.map { r ->
                    CustomReward(
                        id = r.id,
                        emoji = r.emoji,
                        customImagePath = r.customImagePath,
                        title = r.title,
                        desc = r.desc,
                        cost = r.cost,
                        redeemedCount = r.redeemedCount
                    )
                },
                savedPlaylists = playlists.map { p ->
                    SavedPlaylist(id = p.id, name = p.name, url = p.url)
                }
            )
        }.flowOn(Dispatchers.Default).distinctUntilChanged()
    }

    suspend fun getProfileSecurityOnce(email: String): ProfileSecurity? {
        val p = dao.getProfileOnce(email.trim().lowercase()) ?: return null
        return ProfileSecurity(
            enabled = p.securityEnabled,
            salt = p.securitySalt,
            hash = p.securityHash,
            lockOnLoad = p.lockOnLoad
        )
    }

    suspend fun getBundleOnce(email: String): ProfileBundle? {
        val clean = email.trim().lowercase()
        val profile = dao.getProfileOnce(clean) ?: return null
        val tasks = dao.getTasksOnce(clean)
        val steps = dao.getTaskStepsOnce(clean)
        val milestones = dao.getMilestonesOnce(clean)
        val unlocked = dao.getUnlockedMilestonesOnce(clean)
        val rewards = dao.getCustomRewardsOnce(clean)
        val playlists = dao.getSavedPlaylistsOnce(clean)
        val stepsByTask = steps.groupBy { it.taskId }
        val seenList = mutableListOf<String>()
        try {
            val arr = JSONArray(profile.seenWrappedJson)
            for (i in 0 until arr.length()) seenList.add(arr.getString(i))
        } catch (_: Exception) {}
        return ProfileBundle(
            email = profile.email,
            totalWeeks = profile.totalWeeks,
            baseMondayIso = profile.baseMondayIso,
            spentPoints = profile.spentPoints,
            focusSessionsDone = profile.focusSessionsDone,
            security = ProfileSecurity(profile.securityEnabled, profile.securitySalt, profile.securityHash, profile.lockOnLoad),
            seenWrappedPeriods = seenList,
            theme = BackupSyncManager.parseThemeFromJson(context, profile.themeJson),
            tasks = tasks.map { t ->
                ScheduleTask(
                    id = t.id, week = t.week, day = t.day, start = t.startTime, end = t.endTime,
                    title = t.title, category = TaskCategory.fromLabel(t.category),
                    priority = TaskPriority.fromKey(t.priority), points = t.points,
                    sortOrder = t.sortOrder, done = t.done, madeUp = t.madeUp,
                    steps = (stepsByTask[t.id] ?: emptyList()).sortedBy { it.sortOrder }.map { s ->
                        TaskStep(s.id, s.taskId, s.title, s.done, s.sortOrder)
                    }
                )
            },
            milestones = milestones.map { Milestone(it.id, it.percent, it.emoji, it.customImagePath, it.title, it.desc, it.bonusTip) },
            unlockedMilestones = unlocked.groupBy { it.week }.mapValues { e -> e.value.map { it.milestoneId } },
            customRewards = rewards.map { CustomReward(it.id, it.emoji, it.customImagePath, it.title, it.desc, it.cost, it.redeemedCount) },
            savedPlaylists = playlists.map { SavedPlaylist(it.id, it.name, it.url) }
        )
    }

    suspend fun saveBundle(bundle: ProfileBundle) {
        val clean = bundle.email.trim().lowercase()
        dao.upsertProfile(
            ProfileEntity(
                email = clean,
                totalWeeks = bundle.totalWeeks,
                baseMondayIso = bundle.baseMondayIso,
                spentPoints = bundle.spentPoints,
                focusSessionsDone = bundle.focusSessionsDone,
                securityEnabled = bundle.security.enabled,
                securitySalt = bundle.security.salt,
                securityHash = bundle.security.hash,
                lockOnLoad = bundle.security.lockOnLoad,
                seenWrappedJson = JSONArray(bundle.seenWrappedPeriods).toString(),
                themeJson = BackupSyncManager.serializeThemeToJson(bundle.theme).toString(),
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.deleteTasksByProfile(clean)
        dao.deleteStepsByProfile(clean)
        val taskEntities = bundle.tasks.map { t ->
            TaskEntity(
                id = "${clean}_${t.id.removePrefix("${clean}_")}",
                profileEmail = clean,
                week = t.week,
                day = t.day,
                startTime = t.start,
                endTime = t.end,
                title = t.title,
                category = t.category.label,
                priority = t.priority.key,
                points = t.points,
                sortOrder = t.sortOrder,
                done = t.done,
                madeUp = t.madeUp
            )
        }
        val stepEntities = bundle.tasks.flatMap { t ->
            val mappedTaskId = "${clean}_${t.id.removePrefix("${clean}_")}"
            t.steps.map { s ->
                TaskStepEntity(
                    id = "${clean}_${s.id.removePrefix("${clean}_")}",
                    taskId = mappedTaskId,
                    profileEmail = clean,
                    title = s.title,
                    done = s.done,
                    sortOrder = s.sortOrder
                )
            }
        }
        dao.upsertTasks(taskEntities)
        dao.upsertTaskSteps(stepEntities)

        dao.deleteMilestonesByProfile(clean)
        dao.upsertMilestones(bundle.milestones.map { m ->
            MilestoneEntity(
                id = "${clean}_${m.id.removePrefix("${clean}_")}",
                profileEmail = clean,
                percent = m.percent,
                emoji = m.emoji,
                customImagePath = m.customImagePath,
                title = m.title,
                desc = m.desc,
                bonusTip = m.bonusTip
            )
        })

        dao.deleteUnlockedByProfile(clean)
        val unlockedEntities = bundle.unlockedMilestones.flatMap { (wk, ids) ->
            ids.map { mid ->
                UnlockedMilestoneEntity(clean, wk, "${clean}_${mid.removePrefix("${clean}_")}")
            }
        }
        dao.upsertUnlockedMilestones(unlockedEntities)

        dao.deleteRewardsByProfile(clean)
        dao.upsertCustomRewards(bundle.customRewards.map { r ->
            CustomRewardEntity(
                id = "${clean}_${r.id.removePrefix("${clean}_")}",
                profileEmail = clean,
                emoji = r.emoji,
                customImagePath = r.customImagePath,
                title = r.title,
                desc = r.desc,
                cost = r.cost,
                redeemedCount = r.redeemedCount
            )
        })

        dao.deletePlaylistsByProfile(clean)
        dao.upsertSavedPlaylists(bundle.savedPlaylists.map { p ->
            SavedPlaylistEntity(
                id = "${clean}_${p.id.removePrefix("${clean}_")}",
                profileEmail = clean,
                name = p.name,
                url = p.url
            )
        })
    }

    suspend fun deleteProfileCompletely(email: String) {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        dao.deleteTasksByProfile(clean)
        dao.deleteStepsByProfile(clean)
        dao.deleteMilestonesByProfile(clean)
        dao.deleteUnlockedByProfile(clean)
        dao.deleteRewardsByProfile(clean)
        dao.deletePlaylistsByProfile(clean)
        dao.deleteProfile(clean)
    }

    suspend fun upsertTask(email: String, task: ScheduleTask) {
        val clean = email.trim().lowercase()
        dao.upsertTask(
            TaskEntity(
                id = task.id,
                profileEmail = clean,
                week = task.week,
                day = task.day,
                startTime = task.start,
                endTime = task.end,
                title = task.title,
                category = task.category.label,
                priority = task.priority.key,
                points = task.points,
                sortOrder = task.sortOrder,
                done = task.done,
                madeUp = task.madeUp
            )
        )
    }

    suspend fun upsertTasks(email: String, tasks: List<ScheduleTask>) {
        val clean = email.trim().lowercase()
        dao.upsertTasks(tasks.map { task ->
            TaskEntity(
                id = task.id,
                profileEmail = clean,
                week = task.week,
                day = task.day,
                startTime = task.start,
                endTime = task.end,
                title = task.title,
                category = task.category.label,
                priority = task.priority.key,
                points = task.points,
                sortOrder = task.sortOrder,
                done = task.done,
                madeUp = task.madeUp
            )
        })
    }

    suspend fun deleteTask(taskId: String) {
        dao.deleteStepsByTaskId(taskId)
        dao.deleteTaskById(taskId)
    }

    suspend fun upsertStep(email: String, step: TaskStep) {
        dao.upsertTaskStep(
            TaskStepEntity(
                id = step.id,
                taskId = step.taskId,
                profileEmail = email.trim().lowercase(),
                title = step.title,
                done = step.done,
                sortOrder = step.sortOrder
            )
        )
    }

    suspend fun upsertSteps(email: String, steps: List<TaskStep>) {
        val clean = email.trim().lowercase()
        dao.upsertTaskSteps(steps.map { TaskStepEntity(it.id, it.taskId, clean, it.title, it.done, it.sortOrder) })
    }

    suspend fun deleteStep(stepId: String) = dao.deleteTaskStepById(stepId)

    suspend fun upsertMilestone(email: String, milestone: Milestone) {
        dao.upsertMilestone(
            MilestoneEntity(
                id = milestone.id,
                profileEmail = email.trim().lowercase(),
                percent = milestone.percent,
                emoji = milestone.emoji,
                customImagePath = milestone.customImagePath,
                title = milestone.title,
                desc = milestone.desc,
                bonusTip = milestone.bonusTip
            )
        )
    }

    suspend fun deleteMilestone(id: String) = dao.deleteMilestoneById(id)

    suspend fun setUnlockedMilestonesForWeek(email: String, week: Int, ids: List<String>) {
        val clean = email.trim().lowercase()
        dao.deleteUnlockedForWeek(clean, week)
        dao.upsertUnlockedMilestones(ids.map { UnlockedMilestoneEntity(clean, week, it) })
    }

    suspend fun upsertReward(email: String, reward: CustomReward) {
        dao.upsertCustomReward(
            CustomRewardEntity(
                id = reward.id,
                profileEmail = email.trim().lowercase(),
                emoji = reward.emoji,
                customImagePath = reward.customImagePath,
                title = reward.title,
                desc = reward.desc,
                cost = reward.cost,
                redeemedCount = reward.redeemedCount
            )
        )
    }

    suspend fun deleteReward(id: String) = dao.deleteCustomRewardById(id)

    suspend fun upsertPlaylist(email: String, playlist: SavedPlaylist) {
        dao.upsertSavedPlaylist(
            SavedPlaylistEntity(playlist.id, email.trim().lowercase(), playlist.name, playlist.url)
        )
    }

    suspend fun deletePlaylist(id: String) = dao.deleteSavedPlaylistById(id)

    suspend fun updateProfileFields(
        email: String,
        totalWeeks: Int? = null,
        spentPoints: Int? = null,
        focusSessionsDone: Int? = null,
        security: ProfileSecurity? = null,
        seenWrappedPeriods: List<String>? = null,
        theme: ThemeSettings? = null
    ) {
        val clean = email.trim().lowercase()
        val cur = dao.getProfileOnce(clean) ?: return
        dao.upsertProfile(
            cur.copy(
                totalWeeks = totalWeeks ?: cur.totalWeeks,
                spentPoints = spentPoints ?: cur.spentPoints,
                focusSessionsDone = focusSessionsDone ?: cur.focusSessionsDone,
                securityEnabled = security?.enabled ?: cur.securityEnabled,
                securitySalt = security?.salt ?: cur.securitySalt,
                securityHash = security?.hash ?: cur.securityHash,
                lockOnLoad = security?.lockOnLoad ?: cur.lockOnLoad,
                seenWrappedJson = seenWrappedPeriods?.let { JSONArray(it).toString() } ?: cur.seenWrappedJson,
                themeJson = theme?.let { BackupSyncManager.serializeThemeToJson(it).toString() } ?: cur.themeJson,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private fun defaultMilestones(email: String): List<MilestoneEntity> = listOf(
        MilestoneEntity("${email}_m25", email, 25, "☕", "", "Nghỉ giải lao & Cà phê", "Hoàn thành 25% khối lượng tuần. Tự thưởng một ly cà phê hoặc trà ấm.", "Nhịp khởi đầu rất tốt! Giữ vững phong độ nhé."),
        MilestoneEntity("${email}_m50", email, 50, "🎬", "", "Nửa chặng đường tuần", "Đạt mốc 50% tuần! Thưởng 1 tập phim hoặc 30 phút giải trí yêu thích.", "Bạn đã đi được nửa tuần xuất sắc rồi!"),
        MilestoneEntity("${email}_m75", email, 75, "🧋", "", "Món ngon tiếp sức", "Chạm mốc 75%! Tự chiêu đãi một món ăn vặt hoặc trà sữa ngon.", "Chỉ còn 25% nữa là cán đích tuần này!"),
        MilestoneEntity("${email}_m100", email, 100, "🏆", "", "Chinh phục 100% tuần", "Hoàn tất toàn bộ kế hoạch tuần! Tận hưởng ngày nghỉ trọn vẹn.", "Huy hiệu Vàng Tuần: Kỷ luật tạo nên bứt phá!")
    )

    private fun defaultRewards(email: String): List<CustomRewardEntity> = listOf(
        CustomRewardEntity("${email}_r1", email, "🍰", "", "Bánh ngọt / Trà sữa", "Phần thưởng nhanh khi hoàn thành ngày bận rộn", 50, 0),
        CustomRewardEntity("${email}_r2", email, "🎮", "", "1 giờ giải trí tự do", "Chơi game hoặc xem phim không vướng bận", 80, 0),
        CustomRewardEntity("${email}_r3", email, "🍽️", "", "Bữa tối đặc biệt cuối tuần", "Tự thưởng sau một tuần làm việc chăm chỉ", 200, 0),
        CustomRewardEntity("${email}_r4", email, "🎁", "", "Món quà mục tiêu tháng", "Mua món đồ yêu thích khi tích đủ điểm qua nhiều tuần", 450, 0)
    )

    private fun defaultPlaylists(email: String): List<SavedPlaylistEntity> = listOf(
        SavedPlaylistEntity("${email}_pl1", email, "☕ Lofi Beats (Spotify)", "https://open.spotify.com/playlist/37i9dQZF1DWWQRwui0ExPn"),
        SavedPlaylistEntity("${email}_pl2", email, "🎧 Lofi Girl (YouTube)", "https://www.youtube.com/watch?v=jfKfPfyJRdk")
    )

    private fun defaultTasks(email: String): List<TaskEntity> {
        val list = listOf(
            Triple(1, 0, listOf("08:00", "09:30", "Lập mục tiêu tuần & xử lý việc ưu tiên 1", "Công việc", "high", "30", "true")),
            Triple(1, 0, listOf("19:30", "20:15", "Đọc sách chuyên môn 45 phút", "Học tập", "medium", "20", "true")),
            Triple(1, 1, listOf("08:30", "10:00", "Hoàn thiện báo cáo & gửi phản hồi", "Công việc", "high", "30", "false")),
            Triple(1, 1, listOf("17:30", "18:15", "Chạy bộ / Tập thể dục 45 phút", "Sức khỏe", "medium", "20", "false")),
            Triple(1, 2, listOf("09:00", "11:00", "Triển khai đầu việc trọng tâm giữa tuần", "Công việc", "high", "35", "false")),
            Triple(1, 3, listOf("14:00", "15:30", "Thực hành kỹ năng mới / Khóa học online", "Học tập", "medium", "25", "false")),
            Triple(1, 4, listOf("15:00", "16:30", "Tổng kết tiến độ & dọn dẹp hộp thư", "Công việc", "medium", "25", "false")),
            Triple(1, 5, listOf("09:30", "11:00", "Sắp xếp không gian làm việc & cá nhân", "Cá nhân", "low", "20", "false")),
            Triple(1, 6, listOf("20:00", "20:45", "Rà soát mục tiêu & lên lịch Tuần 2", "Cá nhân", "medium", "20", "false")),
            Triple(2, 0, listOf("08:00", "09:30", "Khởi động Tuần 2: Xác định 3 đầu việc cốt lõi", "Công việc", "high", "30", "false")),
            Triple(2, 2, listOf("19:00", "20:00", "Ôn tập kiến thức & ghi chú tổng hợp", "Học tập", "medium", "25", "false")),
            Triple(2, 4, listOf("17:30", "18:15", "Vận động cuối tuần & giãn cơ", "Sức khỏe", "low", "20", "false")),
            Triple(3, 0, listOf("08:30", "10:30", "Đánh giá giữa chặng lộ trình dài hạn", "Công việc", "high", "35", "false")),
            Triple(3, 3, listOf("20:00", "21:00", "Hoàn thành bài tập / Dự án thực hành", "Học tập", "medium", "30", "false")),
            Triple(4, 0, listOf("08:30", "10:00", "Chạy nước rút hoàn tất mục tiêu tháng", "Công việc", "high", "40", "false")),
            Triple(4, 6, listOf("19:30", "20:30", "Tổng kết 4 tuần & tự thưởng thành quả", "Cá nhân", "medium", "30", "false"))
        )
        return list.mapIndexed { idx, (wk, day, data) ->
            TaskEntity(
                id = "${email}_init_${idx + 1}",
                profileEmail = email,
                week = wk,
                day = day,
                startTime = data[0],
                endTime = data[1],
                title = data[2],
                category = data[3],
                priority = data[4],
                points = data[5].toInt(),
                sortOrder = idx,
                done = data[6].toBoolean(),
                madeUp = false
            )
        }
    }
}
