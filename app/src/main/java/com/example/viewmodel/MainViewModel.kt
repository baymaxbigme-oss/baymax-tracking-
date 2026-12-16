package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientAudioEngine
import com.example.data.AppDatabase
import com.example.data.BackupSyncManager
import com.example.data.PreferencesManager
import com.example.data.ProfileBundle
import com.example.data.ScheduleRepository
import com.example.data.ShortcutBindings
import com.example.model.AchievementBadge
import com.example.model.AmbientType
import com.example.model.AppLayoutMode
import com.example.model.ChartMode
import com.example.model.CustomReward
import com.example.model.MainTab
import com.example.model.Milestone
import com.example.model.ProfileSecurity
import com.example.model.SavedPlaylist
import com.example.model.ScheduleTask
import com.example.model.ScheduleViewMode
import com.example.model.SurfaceMode
import com.example.model.TaskCategory
import com.example.model.TaskPriority
import com.example.model.TaskStatusFilter
import com.example.model.TaskStep
import com.example.model.ThemePreset
import com.example.model.ThemeSettings
import com.example.model.ToastMessage
import com.example.model.WrappedPeriodMode
import com.example.model.WrappedStats
import com.example.util.DateUtils
import com.example.util.ImageInspection
import com.example.util.WallpaperUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

data class DayStats(val done: Int, val total: Int, val percent: Int)
data class WeekStats(val done: Int, val total: Int, val percent: Int)

data class FocusTimerState(
    val taskTitle: String = "Phiên tập trung tự do",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val bellEnabled: Boolean = true
)

data class PendingAccountSwitch(
    val email: String,
    val carryOver: Boolean
)

data class PendingWallpaperPrompt(
    val uri: Uri,
    val inspection: ImageInspection
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = ScheduleRepository(application, db.scheduleDao(), prefs)
    private val audioEngine = AmbientAudioEngine()

    val activeEmail: StateFlow<String> = repository.activeProfileEmail
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val savedEmails: StateFlow<List<String>> = repository.savedEmails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentBundle: StateFlow<ProfileBundle?> = repository.activeProfileEmail
        .flatMapLatest { email ->
            repository.ensureProfileSeeded(email)
            repository.observeBundle(email)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _selectedWeek = MutableStateFlow(1)
    val selectedWeek: StateFlow<Int> = _selectedWeek.asStateFlow()

    private val _selectedDay = MutableStateFlow(DateUtils.todayDayIndex())
    val selectedDay: StateFlow<Int> = _selectedDay.asStateFlow()

    private val _currentTab = MutableStateFlow(MainTab.SCHEDULE)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _viewMode = MutableStateFlow(ScheduleViewMode.DAY)
    val viewMode: StateFlow<ScheduleViewMode> = _viewMode.asStateFlow()

    private val _chartMode = MutableStateFlow(ChartMode.DAYS)
    val chartMode: StateFlow<ChartMode> = _chartMode.asStateFlow()

    private val _statusFilter = MutableStateFlow(TaskStatusFilter.ALL)
    val statusFilter: StateFlow<TaskStatusFilter> = _statusFilter.asStateFlow()

    private val _categoryFilter = MutableStateFlow<TaskCategory?>(null)
    val categoryFilter: StateFlow<TaskCategory?> = _categoryFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchAllWeek = MutableStateFlow(false)
    val searchAllWeek: StateFlow<Boolean> = _searchAllWeek.asStateFlow()

    private val _clockText = MutableStateFlow(DateUtils.formatHeaderDateTime())
    val clockText: StateFlow<String> = _clockText.asStateFlow()

    private val _todayIso = MutableStateFlow(DateUtils.todayISO())
    val todayIso: StateFlow<String> = _todayIso.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    // Focus Timer
    private val _focusState = MutableStateFlow(FocusTimerState())
    val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()
    private var focusJob: Job? = null

    // Ambient Audio
    val ambientPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    private val _ambientType = MutableStateFlow(AmbientType.BROWN)
    val ambientType: StateFlow<AmbientType> = _ambientType.asStateFlow()
    private val _ambientVolume = MutableStateFlow(45)
    val ambientVolume: StateFlow<Int> = _ambientVolume.asStateFlow()
    private val _ambientTone = MutableStateFlow(60)
    val ambientTone: StateFlow<Int> = _ambientTone.asStateFlow()

    // Workflow Screen State
    private val _workflowTaskId = MutableStateFlow("")
    val workflowTaskId: StateFlow<String> = _workflowTaskId.asStateFlow()
    private val _workflowWeekFilter = MutableStateFlow<Int?>(null)
    val workflowWeekFilter: StateFlow<Int?> = _workflowWeekFilter.asStateFlow()

    // Security Gate
    private val _startupLockEmail = MutableStateFlow<String?>(null)
    val startupLockEmail: StateFlow<String?> = _startupLockEmail.asStateFlow()
    private val unlockedInSession = mutableSetOf<String>()

    private val _pendingAccountSwitch = MutableStateFlow<PendingAccountSwitch?>(null)
    val pendingAccountSwitch: StateFlow<PendingAccountSwitch?> = _pendingAccountSwitch.asStateFlow()

    private val _pendingMakeupTask = MutableStateFlow<ScheduleTask?>(null)
    val pendingMakeupTask: StateFlow<ScheduleTask?> = _pendingMakeupTask.asStateFlow()

    private val _autoShowWrappedMonth = MutableStateFlow(false)
    val autoShowWrappedMonth: StateFlow<Boolean> = _autoShowWrappedMonth.asStateFlow()

    private val _pendingWallpaperPrompt = MutableStateFlow<PendingWallpaperPrompt?>(null)
    val pendingWallpaperPrompt: StateFlow<PendingWallpaperPrompt?> = _pendingWallpaperPrompt.asStateFlow()

    val savedLayoutMode: StateFlow<AppLayoutMode?> = prefs.layoutMode
        .map { raw ->
            when (raw) {
                "desktop" -> AppLayoutMode.DESKTOP
                "mobile" -> AppLayoutMode.MOBILE
                else -> null
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val shortcutsEnabled: StateFlow<Boolean> = prefs.shortcutsEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val shortcutBindings: StateFlow<ShortcutBindings> = prefs.shortcutBindings
        .stateIn(viewModelScope, SharingStarted.Eagerly, ShortcutBindings())

    init {
        viewModelScope.launch {
            repository.ensureProfileSeeded("")
            // Clock & day rollover watcher
            while (isActive) {
                _clockText.value = DateUtils.formatHeaderDateTime()
                val nowIso = DateUtils.todayISO()
                if (nowIso != _todayIso.value) {
                    _todayIso.value = nowIso
                    postToast("Đã sang ngày mới!", "Lịch trình đã tự động cập nhật sang ngày ${DateUtils.formatShortDate(java.util.Date())}.")
                    checkNewMonthWrapped()
                }
                delay(1000)
            }
        }
        viewModelScope.launch {
            combine(repository.activeProfileEmail, currentBundle) { email, bundle -> email to bundle }
                .collect { (email, bundle) ->
                    if (bundle != null && email.isNotEmpty() && bundle.security.enabled && bundle.security.lockOnLoad && !unlockedInSession.contains(email)) {
                        _startupLockEmail.value = email
                    }
                    if (bundle != null) {
                        if (_selectedWeek.value > bundle.totalWeeks) {
                            _selectedWeek.value = bundle.totalWeeks
                        }
                        checkNewMonthWrapped(bundle)
                    }
                }
        }
    }

    fun dismissToast() {
        _toast.value = null
    }

    fun postToast(title: String, message: String, isReward: Boolean = false, isError: Boolean = false) {
        _toast.value = ToastMessage(System.currentTimeMillis(), title, message, isReward, isError)
    }

    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun selectWeek(week: Int) {
        _selectedWeek.value = week
    }

    fun selectDay(day: Int) {
        _selectedDay.value = day.coerceIn(0, 6)
    }

    fun setViewMode(mode: ScheduleViewMode) {
        _viewMode.value = mode
    }

    fun setChartMode(mode: ChartMode) {
        _chartMode.value = mode
    }

    fun setStatusFilter(filter: TaskStatusFilter) {
        _statusFilter.value = filter
    }

    fun setCategoryFilter(category: TaskCategory?) {
        _categoryFilter.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchAllWeek(allWeek: Boolean) {
        _searchAllWeek.value = allWeek
    }

    fun setLayoutMode(mode: AppLayoutMode) {
        viewModelScope.launch {
            prefs.setLayoutMode(if (mode == AppLayoutMode.DESKTOP) "desktop" else "mobile")
        }
    }

    fun setShortcutsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setShortcutsEnabled(enabled)
        }
    }

    fun updateShortcutBinding(actionKey: String, newKey: String) {
        val current = shortcutBindings.value
        val updated = when (actionKey) {
            "newTask" -> current.copy(newTask = newKey)
            "search" -> current.copy(search = newKey)
            "focusTimer" -> current.copy(focusTimer = newKey)
            "soundModal" -> current.copy(soundModal = newKey)
            "toggleView" -> current.copy(toggleView = newKey)
            "themeModal" -> current.copy(themeModal = newKey)
            "pauseTimer" -> current.copy(pauseTimer = newKey)
            else -> current
        }
        viewModelScope.launch {
            prefs.setShortcutBindings(updated)
        }
    }

    fun resetShortcuts() {
        viewModelScope.launch {
            prefs.setShortcutBindings(ShortcutBindings())
            postToast("Đã khôi phục phím tắt", "Các phím tắt đã quay về mặc định.")
        }
    }

    // --- Stats & Calculations ---
    fun getWeekStats(bundle: ProfileBundle, weekNum: Int): WeekStats {
        val list = bundle.tasks.filter { it.week == weekNum }
        val done = list.count { it.done }
        val total = list.size
        val pct = if (total == 0) 0 else Math.round((done * 100f) / total)
        return WeekStats(done, total, pct)
    }

    fun getDayStats(bundle: ProfileBundle, weekNum: Int, dayIdx: Int): DayStats {
        val list = bundle.tasks.filter { it.week == weekNum && it.day == dayIdx }
        val done = list.count { it.done }
        val total = list.size
        val pct = if (total == 0) 0 else Math.round((done * 100f) / total)
        return DayStats(done, total, pct)
    }

    fun getOverallPercent(bundle: ProfileBundle): Int {
        if (bundle.tasks.isEmpty()) return 0
        val done = bundle.tasks.count { it.done }
        return Math.round((done * 100f) / bundle.tasks.size)
    }

    fun getEarnedPoints(bundle: ProfileBundle): Int {
        val taskPts = bundle.tasks.filter { it.done }.sumOf { it.points }
        return taskPts + bundle.focusSessionsDone * 10
    }

    fun getAvailablePoints(bundle: ProfileBundle): Int {
        return (getEarnedPoints(bundle) - bundle.spentPoints).coerceAtLeast(0)
    }

    fun getStreakDays(bundle: ProfileBundle): Int {
        var streak = 0
        for (w in 1..bundle.totalWeeks) {
            for (d in 0..6) {
                val ds = getDayStats(bundle, w, d)
                if (ds.total > 0 && ds.percent >= 80) streak++
            }
        }
        return streak
    }

    fun getAvailableMakeupCredits(bundle: ProfileBundle): Int {
        val earnedToday = bundle.tasks.count {
            it.done && !it.madeUp && DateUtils.isTodayWeekDay(bundle.baseMondayIso, it.week, it.day)
        }
        val used = bundle.tasks.count { it.done && it.madeUp }
        return (earnedToday - used).coerceAtLeast(0)
    }

    fun getBadges(bundle: ProfileBundle): List<AchievementBadge> {
        val totalDone = bundle.tasks.count { it.done }
        val streak = getStreakDays(bundle)
        val hasFullWeek = (1..bundle.totalWeeks).any { w ->
            val ws = getWeekStats(bundle, w)
            ws.total > 0 && ws.percent == 100
        }
        return listOf(
            AchievementBadge("🌱", "Khởi đầu", totalDone >= 1),
            AchievementBadge("🔥", "Chuỗi 3 ngày", streak >= 3),
            AchievementBadge("⏱️", "Tập trung", bundle.focusSessionsDone >= 1),
            AchievementBadge("👑", "100% Tuần", hasFullWeek)
        )
    }

    fun isTaskHappeningNow(bundle: ProfileBundle, task: ScheduleTask): Boolean {
        if (task.done) return false
        if (!DateUtils.isTodayWeekDay(bundle.baseMondayIso, task.week, task.day)) return false
        val hhmm = DateUtils.currentTimeHHMM()
        return hhmm >= task.start && hhmm <= task.end
    }

    // --- Week & Task Actions ---
    fun addWeek() {
        val bundle = currentBundle.value ?: return
        val newTotal = bundle.totalWeeks + 1
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, totalWeeks = newTotal)
            _selectedWeek.value = newTotal
            postToast("Đã thêm tuần mới", "Tuần $newTotal đã sẵn sàng để bạn lên kế hoạch.")
        }
    }

    fun duplicateCurrentWeek() {
        val bundle = currentBundle.value ?: return
        val srcTasks = bundle.tasks.filter { it.week == _selectedWeek.value }
        if (srcTasks.isEmpty()) {
            postToast("Tuần trống", "Không có công việc nào để nhân bản.", isError = true)
            return
        }
        val nextWeek = _selectedWeek.value + 1
        val now = System.currentTimeMillis()
        val copied = srcTasks.mapIndexed { i, t ->
            t.copy(
                id = "${bundle.email}_dup_${now}_$i",
                week = nextWeek,
                done = false,
                madeUp = false,
                steps = emptyList()
            )
        }
        viewModelScope.launch {
            if (nextWeek > bundle.totalWeeks) {
                repository.updateProfileFields(bundle.email, totalWeeks = nextWeek)
            }
            repository.upsertTasks(bundle.email, copied)
            _selectedWeek.value = nextWeek
            postToast("Đã nhân bản tuần!", "Lịch trình đã được sao chép sang Tuần $nextWeek.")
        }
    }

    fun applyScheduleTemplate(templateKey: String) {
        val bundle = currentBundle.value ?: return
        val wk = _selectedWeek.value
        val now = System.currentTimeMillis()
        val items = when (templateKey) {
            "deepwork" -> listOf(
                ScheduleTask("${bundle.email}_tpl_${now}_0", wk, 0, "08:30", "10:30", "Deep Work: Đầu việc quan trọng nhất", TaskCategory.WORK, TaskPriority.HIGH, 35, 100, false),
                ScheduleTask("${bundle.email}_tpl_${now}_1", wk, 1, "08:30", "10:30", "Deep Work: Phát triển dự án chính", TaskCategory.WORK, TaskPriority.HIGH, 35, 101, false),
                ScheduleTask("${bundle.email}_tpl_${now}_2", wk, 2, "08:30", "10:30", "Deep Work: Xử lý bài toán khó", TaskCategory.WORK, TaskPriority.HIGH, 35, 102, false),
                ScheduleTask("${bundle.email}_tpl_${now}_3", wk, 3, "08:30", "10:30", "Deep Work: Hoàn thiện sản phẩm", TaskCategory.WORK, TaskPriority.HIGH, 35, 103, false),
                ScheduleTask("${bundle.email}_tpl_${now}_4", wk, 4, "15:00", "16:30", "Tổng kết tuần & dọn dẹp hộp thư", TaskCategory.WORK, TaskPriority.MEDIUM, 25, 104, false)
            )
            "study" -> listOf(
                ScheduleTask("${bundle.email}_tpl_${now}_0", wk, 0, "09:00", "11:00", "Ôn tập lý thuyết trọng tâm", TaskCategory.STUDY, TaskPriority.HIGH, 30, 100, false),
                ScheduleTask("${bundle.email}_tpl_${now}_1", wk, 1, "19:30", "21:00", "Làm đề thực hành & chấm điểm", TaskCategory.STUDY, TaskPriority.HIGH, 30, 101, false),
                ScheduleTask("${bundle.email}_tpl_${now}_2", wk, 3, "19:30", "20:30", "Ôn flashcard & ghi chú lỗi sai", TaskCategory.STUDY, TaskPriority.MEDIUM, 25, 102, false),
                ScheduleTask("${bundle.email}_tpl_${now}_3", wk, 5, "09:00", "11:00", "Thi thử mô phỏng 100% thời gian", TaskCategory.STUDY, TaskPriority.HIGH, 40, 103, false)
            )
            else -> listOf(
                ScheduleTask("${bundle.email}_tpl_${now}_0", wk, 0, "06:45", "07:30", "Chạy bộ / Giãn cơ buổi sáng", TaskCategory.HEALTH, TaskPriority.HIGH, 25, 100, false),
                ScheduleTask("${bundle.email}_tpl_${now}_1", wk, 2, "06:45", "07:30", "Tập thể dục & hít thở sâu", TaskCategory.HEALTH, TaskPriority.HIGH, 25, 101, false),
                ScheduleTask("${bundle.email}_tpl_${now}_2", wk, 4, "06:45", "07:30", "Đi bộ ngoài trời 45 phút", TaskCategory.HEALTH, TaskPriority.MEDIUM, 25, 102, false),
                ScheduleTask("${bundle.email}_tpl_${now}_3", wk, 6, "21:00", "21:45", "Đọc sách & thư giãn không màn hình", TaskCategory.PERSONAL, TaskPriority.LOW, 20, 103, false)
            )
        }
        viewModelScope.launch {
            repository.upsertTasks(bundle.email, items)
            postToast("Đã áp dụng mẫu lịch!", "${items.size} đầu việc đã được thêm vào Tuần $wk.")
        }
    }

    fun resetSelectedWeek() {
        val bundle = currentBundle.value ?: return
        val wk = _selectedWeek.value
        val updatedTasks = bundle.tasks.filter { it.week == wk }.map { it.copy(done = false, madeUp = false) }
        val newEarned = bundle.tasks.filter { it.week != wk && it.done }.sumOf { it.points } + bundle.focusSessionsDone * 10
        val clampedSpent = bundle.spentPoints.coerceAtMost(newEarned)
        viewModelScope.launch {
            repository.upsertTasks(bundle.email, updatedTasks)
            repository.setUnlockedMilestonesForWeek(bundle.email, wk, emptyList())
            repository.updateProfileFields(bundle.email, spentPoints = clampedSpent)
            postToast("Đã đặt lại tuần", "Tiến độ Tuần $wk đã về 0%.")
        }
    }

    fun saveTask(
        existingId: String?,
        title: String,
        week: Int,
        day: Int,
        start: String,
        end: String,
        category: TaskCategory,
        priority: TaskPriority,
        points: Int,
        repeatWeekdays: Boolean
    ) {
        val bundle = currentBundle.value ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safePoints = points.coerceIn(5, 500)
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            if (!existingId.isNullOrBlank()) {
                val cur = bundle.tasks.firstOrNull { it.id == existingId } ?: return@launch
                repository.upsertTask(
                    bundle.email,
                    cur.copy(title = cleanTitle, week = week, day = day, start = start, end = end, category = category, priority = priority, points = safePoints)
                )
                postToast("Đã cập nhật", "Công việc \"$cleanTitle\" đã được lưu.")
            } else if (repeatWeekdays) {
                val list = (0..4).map { d ->
                    ScheduleTask(
                        id = "${bundle.email}_t_${now}_$d",
                        week = week, day = d, start = start, end = end,
                        title = cleanTitle, category = category, priority = priority,
                        points = safePoints, sortOrder = bundle.tasks.size + d, done = false
                    )
                }
                repository.upsertTasks(bundle.email, list)
                postToast("Đã thêm lịch lặp tuần", "\"$cleanTitle\" đã được thêm vào T2 – T6 (Tuần $week).")
            } else {
                val task = ScheduleTask(
                    id = "${bundle.email}_t_$now",
                    week = week, day = day, start = start, end = end,
                    title = cleanTitle, category = category, priority = priority,
                    points = safePoints, sortOrder = bundle.tasks.size, done = false
                )
                repository.upsertTask(bundle.email, task)
                postToast("Đã thêm công việc", "\"$cleanTitle\" vào ${DateUtils.DAY_FULL_NAMES[day]} (Tuần $week).")
            }
            _selectedWeek.value = week
            _selectedDay.value = day
        }
    }

    fun deleteTask(task: ScheduleTask) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            repository.deleteTask(task.id)
            val newEarned = bundle.tasks.filter { it.id != task.id && it.done }.sumOf { it.points } + bundle.focusSessionsDone * 10
            if (bundle.spentPoints > newEarned) {
                repository.updateProfileFields(bundle.email, spentPoints = newEarned)
            }
            postToast("Đã xóa công việc", "\"${task.title}\" đã được gỡ khỏi lịch trình.")
        }
    }

    fun moveTaskOrder(task: ScheduleTask, direction: Int) {
        val bundle = currentBundle.value ?: return
        val dayTasks = bundle.tasks
            .filter { it.week == task.week && it.day == task.day }
            .sortedWith(compareBy<ScheduleTask> { it.sortOrder }.thenBy { it.start })
            .toMutableList()
        val idx = dayTasks.indexOfFirst { it.id == task.id }
        val targetIdx = idx + direction
        if (idx == -1 || targetIdx !in dayTasks.indices) return
        val item = dayTasks.removeAt(idx)
        dayTasks.add(targetIdx, item)
        val reordered = dayTasks.mapIndexed { i, t -> t.copy(sortOrder = i) }
        viewModelScope.launch {
            repository.upsertTasks(bundle.email, reordered)
        }
    }

    fun onToggleTaskClicked(task: ScheduleTask) {
        val bundle = currentBundle.value ?: return
        if (DateUtils.isPastWeekDay(bundle.baseMondayIso, task.week, task.day)) {
            if (task.done) {
                postToast("Đã hoàn thành", "Công việc của ngày trước đã được ghi nhận hoàn thành.")
                return
            }
            val credits = getAvailableMakeupCredits(bundle)
            val dtStr = DateUtils.formatShortDate(DateUtils.getDateForWeekDay(bundle.baseMondayIso, task.week, task.day))
            if (credits < 1) {
                postToast("Chưa có Lượt bù!", "Hãy hoàn thành thêm việc của hôm nay để nhận Lượt bù cho việc bỏ lỡ ngày $dtStr.", isError = true)
                return
            }
            _pendingMakeupTask.value = task
            return
        }
        if (DateUtils.isFutureWeekDay(bundle.baseMondayIso, task.week, task.day)) {
            val dtStr = DateUtils.formatShortDate(DateUtils.getDateForWeekDay(bundle.baseMondayIso, task.week, task.day))
            val todayStr = DateUtils.formatShortDate(java.util.Date())
            postToast("Chưa đến ngày!", "Việc này thuộc ngày $dtStr. Chỉ được tích hoàn thành vào đúng ngày hôm nay ($todayStr).", isError = true)
            return
        }

        val nowDone = !task.done
        val updated = task.copy(done = nowDone, madeUp = false)
        viewModelScope.launch {
            repository.upsertTask(bundle.email, updated)
            val newTasks = bundle.tasks.map { if (it.id == task.id) updated else it }
            val updatedBundle = bundle.copy(tasks = newTasks)
            val ws = getWeekStats(updatedBundle, task.week)
            if (nowDone) {
                postToast("Hoàn thành công việc!", "+${task.points} điểm thưởng vào quỹ tích lũy.")
                checkAndUnlockMilestones(updatedBundle, task.week, ws.percent)
            } else {
                val earned = getEarnedPoints(updatedBundle)
                if (bundle.spentPoints > earned) {
                    repository.updateProfileFields(bundle.email, spentPoints = earned)
                }
                val unlockedIds = bundle.unlockedMilestones[task.week].orEmpty()
                val keptIds = unlockedIds.filter { mid ->
                    val m = bundle.milestones.firstOrNull { it.id == mid }
                    m != null && ws.percent >= m.percent
                }
                repository.setUnlockedMilestonesForWeek(bundle.email, task.week, keptIds)
            }
        }
    }

    fun dismissMakeupDialog() {
        _pendingMakeupTask.value = null
    }

    fun confirmMakeupTask() {
        val task = _pendingMakeupTask.value ?: return
        val bundle = currentBundle.value ?: return
        _pendingMakeupTask.value = null
        if (task.done || getAvailableMakeupCredits(bundle) < 1) return
        val updated = task.copy(done = true, madeUp = true)
        viewModelScope.launch {
            repository.upsertTask(bundle.email, updated)
            val newTasks = bundle.tasks.map { if (it.id == task.id) updated else it }
            val updatedBundle = bundle.copy(tasks = newTasks)
            val ws = getWeekStats(updatedBundle, task.week)
            checkAndUnlockMilestones(updatedBundle, task.week, ws.percent)
            _confettiTrigger.value += 1
            postToast("Đã hoàn thành bù!", "Đã dùng 1 Lượt bù cho \"${task.title}\" (+${task.points}đ).", isReward = true)
        }
    }

    private suspend fun checkAndUnlockMilestones(bundle: ProfileBundle, weekNum: Int, pct: Int) {
        val currentUnlocked = bundle.unlockedMilestones[weekNum].orEmpty().toMutableList()
        val newlyUnlocked = mutableListOf<Milestone>()
        bundle.milestones.sortedBy { it.percent }.forEach { m ->
            if (pct >= m.percent && !currentUnlocked.contains(m.id)) {
                currentUnlocked.add(m.id)
                newlyUnlocked.add(m)
            }
        }
        if (newlyUnlocked.isNotEmpty()) {
            repository.setUnlockedMilestonesForWeek(bundle.email, weekNum, currentUnlocked)
            val latest = newlyUnlocked.last()
            _confettiTrigger.value += 1
            postToast("Tuần $weekNum đạt ${latest.percent}%!", "${latest.emoji} Mở khóa: ${latest.title}", isReward = true)
        }
    }

    // --- Workflow Sub-steps ---
    fun openWorkflowForTask(task: ScheduleTask) {
        _workflowWeekFilter.value = task.week
        _workflowTaskId.value = task.id
        _currentTab.value = MainTab.WORKFLOW
    }

    fun setWorkflowWeekFilter(week: Int?) {
        _workflowWeekFilter.value = week
    }

    fun selectWorkflowTask(taskId: String) {
        _workflowTaskId.value = taskId
    }

    fun addWorkflowStep(taskId: String, title: String) {
        val bundle = currentBundle.value ?: return
        val clean = title.trim()
        if (clean.isEmpty()) return
        val task = bundle.tasks.firstOrNull { it.id == taskId } ?: return
        val step = TaskStep(
            id = "${bundle.email}_st_${System.currentTimeMillis()}_${(100..999).random()}",
            taskId = taskId,
            title = clean,
            done = false,
            sortOrder = (task.steps.maxOfOrNull { it.sortOrder } ?: -1) + 1
        )
        viewModelScope.launch {
            repository.upsertStep(bundle.email, step)
        }
    }

    fun addQuickThreeSteps(taskId: String) {
        val bundle = currentBundle.value ?: return
        val task = bundle.tasks.firstOrNull { it.id == taskId } ?: return
        val baseOrder = (task.steps.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val now = System.currentTimeMillis()
        val list = listOf(
            TaskStep("${bundle.email}_st_${now}_1", taskId, "Bước 1: Chuẩn bị & Lên kế hoạch", false, baseOrder),
            TaskStep("${bundle.email}_st_${now}_2", taskId, "Bước 2: Thực hiện nội dung chính", false, baseOrder + 1),
            TaskStep("${bundle.email}_st_${now}_3", taskId, "Bước 3: Kiểm tra & Hoàn thiện", false, baseOrder + 2)
        )
        viewModelScope.launch {
            repository.upsertSteps(bundle.email, list)
            postToast("Đã tạo 3 bước mẫu!", "Bạn có thể tick hoặc sắp xếp lại thứ tự các bước.")
        }
    }

    fun toggleWorkflowStep(task: ScheduleTask, step: TaskStep) {
        val bundle = currentBundle.value ?: return
        val updated = step.copy(done = !step.done)
        viewModelScope.launch {
            repository.upsertStep(bundle.email, updated)
            val newSteps = task.steps.map { if (it.id == step.id) updated else it }
            if (newSteps.isNotEmpty() && newSteps.all { it.done }) {
                postToast("Tuyệt vời! 🎉", "Bạn đã hoàn thành 100% quy trình của \"${task.title}\".", isReward = true)
            }
        }
    }

    fun moveWorkflowStep(task: ScheduleTask, step: TaskStep, direction: Int) {
        val bundle = currentBundle.value ?: return
        val list = task.steps.sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == step.id }
        val target = idx + direction
        if (idx == -1 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        val reordered = list.mapIndexed { i, st -> st.copy(sortOrder = i) }
        viewModelScope.launch {
            repository.upsertSteps(bundle.email, reordered)
        }
    }

    fun deleteWorkflowStep(stepId: String) {
        viewModelScope.launch {
            repository.deleteStep(stepId)
        }
    }

    // --- Milestones & Custom Rewards ---
    fun saveMilestone(
        existingId: String?,
        percent: Int,
        emoji: String,
        customImagePath: String,
        title: String,
        desc: String,
        bonusTip: String
    ) {
        val bundle = currentBundle.value ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safePct = percent.coerceIn(5, 100)
        val item = Milestone(
            id = existingId ?: "${bundle.email}_m_${System.currentTimeMillis()}",
            percent = safePct,
            emoji = emoji.ifBlank { "🎯" },
            customImagePath = customImagePath,
            title = cleanTitle,
            desc = desc.trim().ifBlank { "Đạt mốc $safePct% tuần" },
            bonusTip = bonusTip.trim().ifBlank { "Tuyệt vời! Tiếp tục phát huy nhé." }
        )
        viewModelScope.launch {
            repository.upsertMilestone(bundle.email, item)
            postToast(if (existingId != null) "Đã cập nhật mốc thưởng" else "Đã thêm mốc thưởng", "${item.emoji} Mốc $safePct%: $cleanTitle")
        }
    }

    fun deleteMilestone(id: String) {
        val bundle = currentBundle.value ?: return
        if (bundle.milestones.size <= 1) return
        viewModelScope.launch {
            repository.deleteMilestone(id)
            postToast("Đã xóa mốc thưởng", "Danh sách mốc thưởng đã được cập nhật.")
        }
    }

    fun saveCustomReward(
        existingId: String?,
        emoji: String,
        customImagePath: String,
        title: String,
        desc: String,
        cost: Int
    ) {
        val bundle = currentBundle.value ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val existing = existingId?.let { id -> bundle.customRewards.firstOrNull { it.id == id } }
        val item = CustomReward(
            id = existing?.id ?: "${bundle.email}_r_${System.currentTimeMillis()}",
            emoji = emoji.ifBlank { "🎁" },
            customImagePath = customImagePath,
            title = cleanTitle,
            desc = desc.trim().ifBlank { "Phần thưởng tự chọn" },
            cost = cost.coerceAtLeast(10),
            redeemedCount = existing?.redeemedCount ?: 0
        )
        viewModelScope.launch {
            repository.upsertReward(bundle.email, item)
            postToast(if (existing != null) "Đã cập nhật phần thưởng" else "Đã thêm phần thưởng", "${item.emoji} $cleanTitle (${item.cost}đ)")
        }
    }

    fun deleteCustomReward(id: String) {
        viewModelScope.launch { repository.deleteReward(id) }
    }

    fun redeemReward(reward: CustomReward) {
        val bundle = currentBundle.value ?: return
        val available = getAvailablePoints(bundle)
        if (available < reward.cost) {
            postToast("Chưa đủ điểm", "Bạn cần thêm ${reward.cost - available}đ để đổi thưởng này.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, spentPoints = bundle.spentPoints + reward.cost)
            repository.upsertReward(bundle.email, reward.copy(redeemedCount = reward.redeemedCount + 1))
            _confettiTrigger.value += 1
            postToast("Đổi thưởng thành công!", "Hãy tận hưởng ${reward.emoji} ${reward.title} nhé!", isReward = true)
        }
    }

    // --- Pomodoro Timer ---
    fun prepareFocusForTask(taskTitle: String) {
        _focusState.value = _focusState.value.copy(taskTitle = taskTitle)
    }

    fun setFocusPresetMinutes(minutes: Int) {
        focusJob?.cancel()
        val secs = minutes * 60
        _focusState.value = _focusState.value.copy(
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false
        )
    }

    fun toggleFocusBell(enabled: Boolean) {
        _focusState.value = _focusState.value.copy(bellEnabled = enabled)
    }

    fun toggleFocusRunning() {
        val cur = _focusState.value
        if (cur.isRunning) {
            focusJob?.cancel()
            _focusState.value = cur.copy(isRunning = false)
        } else {
            _focusState.value = cur.copy(isRunning = true)
            focusJob = viewModelScope.launch {
                while (isActive && _focusState.value.remainingSeconds > 0) {
                    delay(1000)
                    val next = (_focusState.value.remainingSeconds - 1).coerceAtLeast(0)
                    _focusState.value = _focusState.value.copy(remainingSeconds = next)
                    if (next == 0) {
                        completeFocusSession()
                        break
                    }
                }
            }
        }
    }

    fun resetFocusTimer() {
        focusJob?.cancel()
        val cur = _focusState.value
        _focusState.value = cur.copy(remainingSeconds = cur.totalSeconds, isRunning = false)
    }

    fun completeFocusSession() {
        focusJob?.cancel()
        val cur = _focusState.value
        if (cur.bellEnabled) audioEngine.playMeditationBell()
        val bundle = currentBundle.value
        if (bundle != null) {
            viewModelScope.launch {
                repository.updateProfileFields(bundle.email, focusSessionsDone = bundle.focusSessionsDone + 1)
            }
        }
        _confettiTrigger.value += 1
        postToast("Hoàn thành phiên tập trung!", "+10 điểm thưởng tập trung đã được cộng.", isReward = true)
        _focusState.value = cur.copy(remainingSeconds = cur.totalSeconds, isRunning = false)
    }

    // --- Ambient Sound & Playlists ---
    fun toggleAmbientPlayback() = audioEngine.toggle()

    fun setAmbientType(type: AmbientType) {
        _ambientType.value = type
        audioEngine.updateParams(type, _ambientVolume.value, _ambientTone.value)
    }

    fun setAmbientVolume(vol: Int) {
        _ambientVolume.value = vol.coerceIn(0, 100)
        audioEngine.updateParams(_ambientType.value, _ambientVolume.value, _ambientTone.value)
    }

    fun setAmbientTone(tone: Int) {
        _ambientTone.value = tone.coerceIn(10, 100)
        audioEngine.updateParams(_ambientType.value, _ambientVolume.value, _ambientTone.value)
    }

    fun savePlaylist(name: String, url: String) {
        val bundle = currentBundle.value ?: return
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) {
            postToast("Thiếu link nhạc", "Hãy dán link Spotify hoặc YouTube trước khi lưu.", isError = true)
            return
        }
        val cleanName = name.trim().ifBlank { "Danh sách của tôi" }
        val pl = SavedPlaylist("${bundle.email}_pl_${System.currentTimeMillis()}", cleanName, cleanUrl)
        viewModelScope.launch {
            repository.upsertPlaylist(bundle.email, pl)
            postToast("Đã lưu danh sách phát!", "\"$cleanName\" đã được thêm vào phím tắt.")
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    // --- Theme & Wallpaper ---
    fun selectThemePreset(preset: ThemePreset) {
        val bundle = currentBundle.value ?: return
        val newTheme = bundle.theme.copy(
            preset = preset,
            customImagePath = "",
            useBundledWallpaper = false,
            customBgColorHex = null,
            accentColorHex = preset.defaultAccentHex,
            autoDarkFromImage = false
        )
        viewModelScope.launch { repository.updateProfileFields(bundle.email, theme = newTheme) }
    }

    fun updateThemeSettings(transform: (ThemeSettings) -> ThemeSettings) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch { repository.updateProfileFields(bundle.email, theme = transform(bundle.theme)) }
    }

    fun applyPickedWallpaper(uri: Uri) {
        viewModelScope.launch {
            val info = WallpaperUtils.inspectImage(getApplication(), uri)
            if (info != null && info.isLarge) {
                _pendingWallpaperPrompt.value = PendingWallpaperPrompt(uri, info)
            } else {
                finalizeWallpaperPick(uri, optimize = true, toastMsg = "Hình nền và màu sắc đồng bộ đã được áp dụng.")
            }
        }
    }

    fun dismissWallpaperPrompt() {
        _pendingWallpaperPrompt.value = null
    }

    fun resolveWallpaperPrompt(optimize: Boolean) {
        val pending = _pendingWallpaperPrompt.value ?: return
        _pendingWallpaperPrompt.value = null
        val msg = if (optimize) {
            "Đã tối ưu ảnh và đồng bộ màu giao diện."
        } else {
            "Đã áp dụng ảnh gốc của bạn."
        }
        viewModelScope.launch {
            finalizeWallpaperPick(pending.uri, optimize = optimize, toastMsg = msg)
        }
    }

    private suspend fun finalizeWallpaperPick(uri: Uri, optimize: Boolean, toastMsg: String) {
        val bundle = currentBundle.value ?: return
        val path = WallpaperUtils.savePickedImage(
            context = getApplication(),
            uri = uri,
            prefix = "wallpaper",
            maxDim = 1920,
            quality = 82,
            optimize = optimize
        )
        if (path == null) {
            postToast("Không thể đọc ảnh", "Vui lòng thử chọn một ảnh khác.", isError = true)
            return
        }
        val extracted = WallpaperUtils.extractThemeFromFile(path)
        val newTheme = bundle.theme.copy(
            customImagePath = path,
            useBundledWallpaper = false,
            customBgColorHex = null,
            accentColorHex = extracted.accentColorHex,
            autoDarkFromImage = extracted.isDark
        )
        repository.updateProfileFields(bundle.email, theme = newTheme)
        postToast("Đã đổi hình nền & đồng bộ màu!", toastMsg)
    }

    fun applyPickedAppIcon(uri: Uri) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            val path = WallpaperUtils.savePickedImage(getApplication(), uri, "appicon", maxDim = 256, quality = 95)
            if (path != null) {
                repository.updateProfileFields(
                    bundle.email,
                    theme = bundle.theme.copy(appIconImagePath = path, useBundledAppIcon = false)
                )
                postToast("Đã đổi biểu tượng!", "Icon đầu trang đã được cập nhật từ ảnh của bạn.")
            }
        }
    }

    suspend fun savePickedIconForPicker(uri: Uri, prefix: String): String? {
        return WallpaperUtils.savePickedImage(getApplication(), uri, prefix, maxDim = 256, quality = 95)
    }

    fun resetThemeToDefault() {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, theme = ThemeSettings())
            postToast("Đã khôi phục", "Giao diện đã quay về màu nền mặc định.")
        }
    }

    // --- Account Profiles & PIN Security ---
    fun requestSwitchAccount(email: String, carryOverIfNew: Boolean, providedSecret: String = "") {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val existingSec = repository.getProfileSecurityOnce(clean)
            if (existingSec != null && existingSec.enabled && existingSec.hash.isNotBlank() && clean != activeEmail.value) {
                if (providedSecret.isNotEmpty() && BackupSyncManager.hashSecret(providedSecret, existingSec.salt) == existingSec.hash) {
                    unlockedInSession.add(clean)
                    completeSwitchAccount(clean, carryOverIfNew)
                } else {
                    _pendingAccountSwitch.value = PendingAccountSwitch(clean, carryOverIfNew)
                }
            } else {
                completeSwitchAccount(clean, carryOverIfNew)
            }
        }
    }

    fun dismissPendingAccountSwitch() {
        _pendingAccountSwitch.value = null
    }

    suspend fun verifyPendingAccountSwitch(secret: String): Boolean {
        val pending = _pendingAccountSwitch.value ?: return false
        val sec = repository.getProfileSecurityOnce(pending.email) ?: return false
        val ok = BackupSyncManager.hashSecret(secret, sec.salt) == sec.hash
        if (ok) {
            unlockedInSession.add(pending.email)
            _pendingAccountSwitch.value = null
            completeSwitchAccount(pending.email, pending.carryOver)
        }
        return ok
    }

    private suspend fun completeSwitchAccount(cleanEmail: String, carryOver: Boolean) {
        val snapshot = if (carryOver) currentBundle.value else null
        repository.ensureProfileSeeded(cleanEmail, snapshot)
        repository.setActiveProfileEmail(cleanEmail)
        postToast("Đã chuyển tài khoản!", "Đang sử dụng hồ sơ: $cleanEmail")
    }

    fun logoutToGuest() {
        viewModelScope.launch {
            repository.setActiveProfileEmail("")
            postToast("Đã đăng xuất", "Đã chuyển về chế độ Khách.")
        }
    }

    fun removeSavedAccount(email: String) {
        viewModelScope.launch {
            if (activeEmail.value == email) {
                repository.setActiveProfileEmail("")
            }
            repository.deleteProfileCompletely(email)
        }
    }

    fun enableProfileSecurity(secret: String, lockOnLoad: Boolean) {
        val bundle = currentBundle.value ?: return
        if (secret.length < 4) {
            postToast("Mật khẩu quá ngắn", "Vui lòng nhập ít nhất 4 ký tự hoặc 4 chữ số.", isError = true)
            return
        }
        val salt = BackupSyncManager.generateSaltHex()
        val hash = BackupSyncManager.hashSecret(secret, salt)
        unlockedInSession.add(bundle.email)
        viewModelScope.launch {
            repository.updateProfileFields(
                bundle.email,
                security = ProfileSecurity(enabled = true, salt = salt, hash = hash, lockOnLoad = lockOnLoad)
            )
            postToast("Đã bật bảo mật!", "Mật khẩu bảo vệ đã được lưu cho tài khoản này.")
        }
    }

    fun updateLockOnLoad(lockOnLoad: Boolean) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, security = bundle.security.copy(lockOnLoad = lockOnLoad))
            postToast("Đã cập nhật", if (lockOnLoad) "Sẽ yêu cầu mật khẩu khi mở lại ứng dụng." else "Đã tắt khóa tự động khi mở ứng dụng.")
        }
    }

    fun verifyCurrentSecret(secret: String): Boolean {
        val sec = currentBundle.value?.security ?: return false
        return sec.enabled && BackupSyncManager.hashSecret(secret, sec.salt) == sec.hash
    }

    fun disableProfileSecurity() {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, security = ProfileSecurity())
            postToast("Đã gỡ bảo mật", "Tài khoản không còn yêu cầu mật khẩu.")
        }
    }

    fun unlockStartupProfile(secret: String): Boolean {
        val bundle = currentBundle.value ?: return false
        val ok = BackupSyncManager.hashSecret(secret, bundle.security.salt) == bundle.security.hash
        if (ok) {
            unlockedInSession.add(bundle.email)
            _startupLockEmail.value = null
        }
        return ok
    }

    fun fallbackStartupToGuest() {
        _startupLockEmail.value = null
        viewModelScope.launch {
            repository.setActiveProfileEmail("")
            postToast("Chế độ Khách", "Bạn đang tạm dùng chế độ Khách.")
        }
    }

    // --- Backup, ICS & TGBSYNC ---
    fun buildIcsText(): String? {
        val bundle = currentBundle.value ?: return null
        val wk = _selectedWeek.value
        if (bundle.tasks.none { it.week == wk }) {
            postToast("Tuần trống", "Chưa có công việc nào trong tuần này để xuất.", isError = true)
            return null
        }
        return BackupSyncManager.exportToIcs(wk, bundle.baseMondayIso, bundle.tasks)
    }

    fun buildJsonBackupText(): String? {
        val bundle = currentBundle.value ?: return null
        return BackupSyncManager.exportProfileToJson(bundle, embedImages = true).toString(2)
    }

    fun importJsonBackup(jsonText: String) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            try {
                val parsed = BackupSyncManager.parseProfileFromJson(getApplication(), JSONObject(jsonText), bundle.email)
                repository.saveBundle(parsed)
                postToast("Khôi phục thành công!", "Toàn bộ lịch trình và phần thưởng đã được nạp.")
            } catch (_: Exception) {
                postToast("File không hợp lệ", "Vui lòng chọn đúng file sao lưu JSON.", isError = true)
            }
        }
    }

    fun buildTgbSyncText(verifiedPassword: String?): String? {
        val bundle = currentBundle.value ?: return null
        return try {
            BackupSyncManager.buildTgbSyncPackage(bundle, verifiedPassword)
        } catch (_: Exception) {
            postToast("Lỗi tạo gói đồng bộ", "Không thể đóng gói dữ liệu.", isError = true)
            null
        }
    }

    fun importTgbSyncText(rawText: String, password: String?): Boolean {
        return try {
            val imported = BackupSyncManager.parseTgbSyncPackage(getApplication(), rawText, password)
            viewModelScope.launch {
                val targetEmail = imported.email
                repository.saveBundle(imported)
                if (targetEmail.isNotEmpty()) unlockedInSession.add(targetEmail)
                repository.setActiveProfileEmail(targetEmail)
                postToast(
                    "Đồng bộ thành công!",
                    if (targetEmail.isNotEmpty()) "Đã khôi phục toàn bộ dữ liệu & giao diện cho $targetEmail."
                    else "Đã khôi phục dữ liệu từ thiết bị khác."
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    // --- Wrapped Calculations ---
    fun getWrappedPeriodOptions(bundle: ProfileBundle, mode: WrappedPeriodMode): List<Pair<String, String>> {
        val now = java.util.Date()
        return if (mode == WrappedPeriodMode.MONTH) {
            val curYM = DateUtils.getYearMonth(now)
            bundle.tasks.map { DateUtils.getYearMonth(DateUtils.getDateForWeekDay(bundle.baseMondayIso, it.week, it.day)) }
                .distinct()
                .filter { it < curYM }
                .sortedDescending()
                .map { ym ->
                    val parts = ym.split("-")
                    ym to "Tháng ${parts[1]}/${parts[0]}"
                }
        } else {
            val curHalf = DateUtils.getHalfYearKey(now)
            bundle.tasks.map { DateUtils.getHalfYearKey(DateUtils.getDateForWeekDay(bundle.baseMondayIso, it.week, it.day)) }
                .distinct()
                .filter { it < curHalf }
                .sortedDescending()
                .map { hk ->
                    val parts = hk.split("-")
                    val label = if (parts[1] == "H1") "6 tháng đầu ${parts[0]} (T1–T6)" else "6 tháng cuối ${parts[0]} (T7–T12)"
                    hk to label
                }
        }
    }

    fun computeWrappedStats(
        bundle: ProfileBundle,
        mode: WrappedPeriodMode,
        periodKey: String?,
        isDemo: Boolean
    ): WrappedStats {
        if (isDemo || periodKey == null) {
            val doneTasks = bundle.tasks.filter { it.done }
            val total = bundle.tasks.size.coerceAtLeast(16)
            val doneCount = doneTasks.size.coerceAtLeast(12)
            val rate = ((doneCount * 100f) / total).toInt().coerceIn(0, 100)
            val pts = doneTasks.sumOf { it.points }.coerceAtLeast(340)
            val madeUp = doneTasks.count { it.madeUp }.coerceAtLeast(2)
            val redeemed = bundle.customRewards.sumOf { it.redeemedCount }.coerceAtLeast(3)
            val focus = bundle.focusSessionsDone.coerceAtLeast(5)
            return WrappedStats(
                periodLabel = if (mode == WrappedPeriodMode.MONTH) "Tháng Demo (Trình chiếu mẫu)" else "6 Tháng Demo (Trình chiếu mẫu)",
                totalTasks = total,
                doneTasks = doneCount,
                completionRate = rate,
                pointsEarned = pts,
                madeUpCount = madeUp,
                redeemedTotal = redeemed,
                focusSessions = focus,
                topCategoryText = "Công việc (6 việc)",
                titleBadge = "Chiến Binh Kỷ Luật 🏆",
                highlight = "Đạt tỷ lệ hoàn thành ấn tượng $rate% với $focus phiên tập trung sâu!"
            )
        }

        val periodTasks = bundle.tasks.filter { t ->
            val dt = DateUtils.getDateForWeekDay(bundle.baseMondayIso, t.week, t.day)
            if (mode == WrappedPeriodMode.MONTH) DateUtils.getYearMonth(dt) == periodKey
            else DateUtils.getHalfYearKey(dt) == periodKey
        }
        val total = periodTasks.size
        val doneList = periodTasks.filter { it.done }
        val doneCount = doneList.size
        val rate = if (total == 0) 0 else Math.round((doneCount * 100f) / total)
        val pts = doneList.sumOf { it.points }
        val madeUp = doneList.count { it.madeUp }
        val redeemed = bundle.customRewards.sumOf { it.redeemedCount }
        val focus = bundle.focusSessionsDone

        val topCat = doneList.groupingBy { it.category }.eachCount().maxByOrNull { it.value }
        val topCatText = topCat?.let { "${it.key.label} (${it.value} việc)" } ?: "Chưa có"

        val (badge, highlight) = when {
            rate >= 85 && doneCount >= 5 -> "Chiến Binh Kỷ Luật 🏆" to "Đạt tỷ lệ hoàn thành ấn tượng $rate% trong kỳ!"
            focus >= 3 -> "Bậc Thầy Tập Trung 🎯" to "Duy trì nhịp độ tập trung sâu cực kỳ ổn định."
            madeUp >= 1 -> "Người Không Bỏ Cuộc 🔄" to "Đã chủ động hoàn thành bù $madeUp công việc bỏ lỡ!"
            doneCount >= 1 -> "Nhịp Độ Bền Bỉ ⚡" to "Đã hoàn thành $doneCount công việc và tích lũy ${pts}đ."
            else -> "Người Khởi Hành 🌱" to "Mỗi bước nhỏ đều tạo nên sự thay đổi lớn!"
        }
        val periodLabel = getWrappedPeriodOptions(bundle, mode).firstOrNull { it.first == periodKey }?.second ?: periodKey
        return WrappedStats(periodLabel, total, doneCount, rate, pts, madeUp, redeemed, focus, topCatText, badge, highlight)
    }

    private fun checkNewMonthWrapped(bundle: ProfileBundle? = currentBundle.value) {
        bundle ?: return
        val prevYM = DateUtils.getPreviousMonthKey()
        val hasPrev = bundle.tasks.any { DateUtils.getYearMonth(DateUtils.getDateForWeekDay(bundle.baseMondayIso, it.week, it.day)) == prevYM }
        if (hasPrev && !bundle.seenWrappedPeriods.contains(prevYM)) {
            _autoShowWrappedMonth.value = true
            viewModelScope.launch {
                repository.updateProfileFields(bundle.email, seenWrappedPeriods = bundle.seenWrappedPeriods + prevYM)
            }
        }
    }

    fun consumeAutoWrappedFlag() {
        _autoShowWrappedMonth.value = false
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
