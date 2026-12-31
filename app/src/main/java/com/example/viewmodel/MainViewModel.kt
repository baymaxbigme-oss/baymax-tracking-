package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientAudioEngine
import com.example.data.AppDatabase
import com.example.data.BackupSyncManager
import com.example.data.NotificationSettings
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
import com.example.notifications.NotificationHelper
import com.example.notifications.NotificationScheduler
import com.example.util.DateUtils
import com.example.util.ImageInspection
import com.example.util.WallpaperUtils
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

@Immutable
data class DayStats(val done: Int, val total: Int, val percent: Int)

@Immutable
data class WeekStats(val done: Int, val total: Int, val percent: Int)

@Immutable
data class ProfileMetrics(
    val weekStatsMap: Map<Int, WeekStats> = emptyMap(),
    val dayStatsMap: Map<Long, DayStats> = emptyMap(),
    val overallPercent: Int = 0,
    val earnedPoints: Int = 0,
    val availablePoints: Int = 0,
    val streakDays: Int = 0,
    val makeupCredits: Int = 0,
    val badges: List<AchievementBadge> = emptyList()
) {
    fun weekStats(weekNum: Int): WeekStats = weekStatsMap[weekNum] ?: EMPTY_WEEK
    fun dayStats(weekNum: Int, dayIdx: Int): DayStats = dayStatsMap[keyFor(weekNum, dayIdx)] ?: EMPTY_DAY

    companion object {
        private val EMPTY_WEEK = WeekStats(0, 0, 0)
        private val EMPTY_DAY = DayStats(0, 0, 0)
        fun keyFor(weekNum: Int, dayIdx: Int): Long = (weekNum.toLong() shl 4) or (dayIdx.toLong() and 0xFL)
    }
}

@Immutable
data class FocusTimerState(
    val taskTitle: String = "Phiên tập trung tự do",
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val bellEnabled: Boolean = true
)

enum class DuplicateConflictMode(val label: String, val desc: String) {
    OVERWRITE("Ghi đè việc trùng", "Thay thế các việc cùng tên hoặc trùng giờ bắt đầu ở tuần đích"),
    SKIP("Bỏ qua việc trùng", "Chỉ sao chép những việc chưa có ở tuần đích"),
    KEEP_BOTH("Giữ cả hai", "Sao chép toàn bộ và giữ nguyên việc cũ ở tuần đích")
}

@Immutable
data class DuplicatePreview(
    val totalSelected: Int,
    val conflictCount: Int,
    val willCopyCount: Int
)

@Immutable
data class PendingAccountSwitch(
    val email: String,
    val carryOver: Boolean
)

@Immutable
data class PendingWallpaperPrompt(
    val uri: Uri,
    val inspection: ImageInspection
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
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

    private val _liveThemePreview = MutableStateFlow<ThemeSettings?>(null)
    val effectiveThemeSettings: StateFlow<ThemeSettings> = combine(currentBundle, _liveThemePreview) { bundle, preview ->
        preview ?: bundle?.theme ?: ThemeSettings()
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, ThemeSettings())

    val profileMetrics: StateFlow<ProfileMetrics> = currentBundle
        .map { bundle -> computeMetrics(bundle) }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileMetrics())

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

    private val _nowHHMM = MutableStateFlow(DateUtils.currentTimeHHMM())
    val nowHHMM: StateFlow<String> = _nowHHMM.asStateFlow()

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
    private var lastAutoSelectedEmail: String? = null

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

    val notificationSettings: StateFlow<NotificationSettings> = prefs.notificationSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationSettings())

    val hasPromptedNotificationPermission: StateFlow<Boolean> = prefs.hasPromptedNotificationPermission
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        NotificationHelper.ensureChannels(application)
        viewModelScope.launch {
            repository.ensureProfileSeeded("")
            // Clock & day rollover watcher
            while (isActive) {
                _clockText.value = DateUtils.formatHeaderDateTime()
                val hhmm = DateUtils.currentTimeHHMM()
                if (hhmm != _nowHHMM.value) {
                    _nowHHMM.value = hhmm
                }
                val nowIso = DateUtils.todayISO()
                if (nowIso != _todayIso.value) {
                    _todayIso.value = nowIso
                    val bundleNow = currentBundle.value
                    if (bundleNow != null) {
                        val realWk = DateUtils.currentRealWeek(bundleNow.baseMondayIso, bundleNow.totalWeeks)
                        _selectedWeek.value = realWk
                        _selectedDay.value = DateUtils.todayDayIndex()
                    }
                    WidgetUpdater.triggerAsyncUpdate(getApplication())
                    postToast("Ohayou~! Sang ngày mới rồi nè! 🌸", "Hôm nay cũng cùng nhau cố gắng nhé! (${DateUtils.formatShortDate(java.util.Date())})")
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
                        if (lastAutoSelectedEmail != bundle.email) {
                            lastAutoSelectedEmail = bundle.email
                            _selectedWeek.value = DateUtils.currentRealWeek(bundle.baseMondayIso, bundle.totalWeeks)
                            _selectedDay.value = DateUtils.todayDayIndex()
                        } else if (_selectedWeek.value > bundle.totalWeeks) {
                            _selectedWeek.value = bundle.totalWeeks
                        }
                        checkNewMonthWrapped(bundle)
                    }
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            combine(
                currentBundle.map { b -> b?.let { ScheduleSnapshot(it.email, it.totalWeeks, it.baseMondayIso, it.tasks) } }.distinctUntilChanged(),
                notificationSettings
            ) { snap, notifSettings -> snap to notifSettings }
                .debounce(200)
                .collect { (snap, notifSettings) ->
                    val bundle = currentBundle.value
                    if (snap != null && bundle != null && bundle.email == snap.email) {
                        NotificationScheduler.rescheduleForBundle(getApplication(), bundle, notifSettings)
                        WidgetUpdater.updateAllBlocking(getApplication())
                    }
                }
        }
    }

    private data class ScheduleSnapshot(
        val email: String,
        val totalWeeks: Int,
        val baseMondayIso: String,
        val tasks: List<ScheduleTask>
    )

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

    fun jumpToTodayWeek() {
        val bundle = currentBundle.value ?: return
        val rawWk = DateUtils.rawRealWeekIndex(bundle.baseMondayIso).coerceAtLeast(1)
        if (rawWk > bundle.totalWeeks) {
            viewModelScope.launch {
                repository.updateProfileFields(bundle.email, totalWeeks = rawWk)
                _selectedWeek.value = rawWk
                _selectedDay.value = DateUtils.todayDayIndex()
                postToast("New update desu~! Sang tuần mới rồi nè!", "Đã mở Tuần $rawWk (hôm nay). Ganbatte!")
            }
        } else {
            _selectedWeek.value = rawWk
            _selectedDay.value = DateUtils.todayDayIndex()
        }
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

    // --- Notification Preferences ---
    fun updateNotificationSettings(transform: (NotificationSettings) -> NotificationSettings) {
        viewModelScope.launch {
            prefs.updateNotificationSettings(transform)
        }
    }

    fun markNotificationPermissionPrompted() {
        viewModelScope.launch {
            prefs.markNotificationPermissionPrompted()
        }
    }

    fun rescheduleNotificationsNow() {
        viewModelScope.launch(Dispatchers.IO) {
            NotificationScheduler.rescheduleAll(getApplication())
        }
    }

    fun sendTestNotificationNow() {
        val ctx = getApplication<Application>()
        if (!NotificationHelper.hasNotificationPermission(ctx)) {
            postToast("Chưa có quyền thông báo", "Hãy bật quyền thông báo cho ứng dụng trước.", isError = true)
            return
        }
        val bundle = currentBundle.value
        val todayTasks = bundle?.tasks.orEmpty().filter {
            bundle != null && DateUtils.isTodayWeekDay(bundle.baseMondayIso, it.week, it.day)
        }
        NotificationHelper.sendTestNotifications(
            context = ctx,
            streakDays = profileMetrics.value.streakDays,
            doneToday = todayTasks.count { it.done },
            totalToday = todayTasks.size
        )
        postToast("Đã gửi thông báo thử!", "Kiểm tra thanh thông báo của thiết bị.")
    }

    fun getScheduledNotificationCount(): Int {
        return NotificationScheduler.countUpcomingTasks(
            currentBundle.value,
            notificationSettings.value.taskLeadMinutes
        )
    }

    // --- Stats & Calculations (Single-pass O(N) precomputed) ---
    private fun computeMetrics(bundle: ProfileBundle?): ProfileMetrics {
        if (bundle == null) return ProfileMetrics()
        val weekTotals = HashMap<Int, Int>(bundle.totalWeeks)
        val weekDones = HashMap<Int, Int>(bundle.totalWeeks)
        val dayTotals = HashMap<Long, Int>(bundle.totalWeeks * 7)
        val dayDones = HashMap<Long, Int>(bundle.totalWeeks * 7)

        var totalDone = 0
        var taskPoints = 0
        var earnedTodayForMakeup = 0
        var usedMakeup = 0

        bundle.tasks.forEach { t ->
            weekTotals[t.week] = (weekTotals[t.week] ?: 0) + 1
            val dk = ProfileMetrics.keyFor(t.week, t.day)
            dayTotals[dk] = (dayTotals[dk] ?: 0) + 1
            if (t.done) {
                totalDone++
                taskPoints += t.points
                weekDones[t.week] = (weekDones[t.week] ?: 0) + 1
                dayDones[dk] = (dayDones[dk] ?: 0) + 1
                if (t.madeUp) {
                    usedMakeup++
                } else if (DateUtils.isTodayWeekDay(bundle.baseMondayIso, t.week, t.day)) {
                    earnedTodayForMakeup++
                }
            }
        }

        val weekStatsMap = HashMap<Int, WeekStats>(bundle.totalWeeks)
        var hasFullWeek = false
        for (w in 1..bundle.totalWeeks) {
            val tot = weekTotals[w] ?: 0
            val dn = weekDones[w] ?: 0
            val pct = if (tot == 0) 0 else Math.round((dn * 100f) / tot)
            if (tot > 0 && pct == 100) hasFullWeek = true
            weekStatsMap[w] = WeekStats(dn, tot, pct)
        }

        val dayStatsMap = HashMap<Long, DayStats>(dayTotals.size)
        var streak = 0
        dayTotals.forEach { (dk, tot) ->
            val dn = dayDones[dk] ?: 0
            val pct = if (tot == 0) 0 else Math.round((dn * 100f) / tot)
            dayStatsMap[dk] = DayStats(dn, tot, pct)
            if (tot > 0 && pct >= 80) streak++
        }

        val overall = if (bundle.tasks.isEmpty()) 0 else Math.round((totalDone * 100f) / bundle.tasks.size)
        val earned = taskPoints + bundle.focusSessionsDone * 10
        val available = (earned - bundle.spentPoints).coerceAtLeast(0)
        val makeup = (earnedTodayForMakeup - usedMakeup).coerceAtLeast(0)
        val badges = listOf(
            AchievementBadge("🌱", "Khởi đầu", totalDone >= 1),
            AchievementBadge("🔥", "Chuỗi 3 ngày", streak >= 3),
            AchievementBadge("⏱️", "Tập trung", bundle.focusSessionsDone >= 1),
            AchievementBadge("👑", "100% Tuần", hasFullWeek)
        )
        return ProfileMetrics(
            weekStatsMap = weekStatsMap,
            dayStatsMap = dayStatsMap,
            overallPercent = overall,
            earnedPoints = earned,
            availablePoints = available,
            streakDays = streak,
            makeupCredits = makeup,
            badges = badges
        )
    }

    fun getWeekStats(bundle: ProfileBundle, weekNum: Int): WeekStats {
        if (currentBundle.value === bundle) return profileMetrics.value.weekStats(weekNum)
        val list = bundle.tasks.filter { it.week == weekNum }
        val done = list.count { it.done }
        val total = list.size
        val pct = if (total == 0) 0 else Math.round((done * 100f) / total)
        return WeekStats(done, total, pct)
    }

    fun getDayStats(bundle: ProfileBundle, weekNum: Int, dayIdx: Int): DayStats {
        if (currentBundle.value === bundle) return profileMetrics.value.dayStats(weekNum, dayIdx)
        val list = bundle.tasks.filter { it.week == weekNum && it.day == dayIdx }
        val done = list.count { it.done }
        val total = list.size
        val pct = if (total == 0) 0 else Math.round((done * 100f) / total)
        return DayStats(done, total, pct)
    }

    fun getOverallPercent(bundle: ProfileBundle): Int {
        if (currentBundle.value === bundle) return profileMetrics.value.overallPercent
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

    fun getAvailableMakeupCredits(bundle: ProfileBundle): Int {
        val earnedToday = bundle.tasks.count {
            it.done && !it.madeUp && DateUtils.isTodayWeekDay(bundle.baseMondayIso, it.week, it.day)
        }
        val used = bundle.tasks.count { it.done && it.madeUp }
        return (earnedToday - used).coerceAtLeast(0)
    }

    fun isTaskHappeningNow(bundle: ProfileBundle, task: ScheduleTask, hhmm: String = _nowHHMM.value): Boolean {
        if (task.done) return false
        if (!DateUtils.isTodayWeekDay(bundle.baseMondayIso, task.week, task.day)) return false
        return hhmm >= task.start && hhmm <= task.end
    }

    // --- Week & Task Actions ---
    fun addWeek() {
        val bundle = currentBundle.value ?: return
        val newTotal = bundle.totalWeeks + 1
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, totalWeeks = newTotal)
            _selectedWeek.value = newTotal
            postToast("Yattaaa! Thành công rồi!", "Tuần $newTotal đã sẵn sàng! Hôm nay cũng cùng nhau cố gắng nhé!")
        }
    }

    private fun isDuplicateTask(a: ScheduleTask, b: ScheduleTask): Boolean {
        return a.day == b.day && (
            a.title.trim().equals(b.title.trim(), ignoreCase = true) ||
                a.start.trim() == b.start.trim()
            )
    }

    fun previewDuplicateWeek(
        bundle: ProfileBundle,
        sourceWeek: Int,
        targetWeek: Int,
        selectedDays: Set<Int>,
        conflictMode: DuplicateConflictMode
    ): DuplicatePreview {
        val srcTasks = bundle.tasks.filter { it.week == sourceWeek && it.day in selectedDays }
        val dstTasks = bundle.tasks.filter { it.week == targetWeek && it.day in selectedDays }
        val conflicts = if (sourceWeek == targetWeek) 0 else srcTasks.count { s -> dstTasks.any { d -> isDuplicateTask(s, d) } }
        val willCopy = when (conflictMode) {
            DuplicateConflictMode.OVERWRITE -> srcTasks.size
            DuplicateConflictMode.SKIP -> (srcTasks.size - conflicts).coerceAtLeast(0)
            DuplicateConflictMode.KEEP_BOTH -> srcTasks.size
        }
        return DuplicatePreview(srcTasks.size, conflicts, willCopy)
    }

    fun duplicateWeekAdvanced(
        sourceWeek: Int,
        targetWeek: Int,
        selectedDays: Set<Int>,
        conflictMode: DuplicateConflictMode
    ) {
        val bundle = currentBundle.value ?: return
        if (selectedDays.isEmpty()) {
            postToast("Ara ara~ Chưa chọn ngày nào!", "Chọn ít nhất 1 thứ (T2–CN) để nhân bản nha~", isError = true)
            return
        }
        if (sourceWeek == targetWeek) {
            postToast("Oopsie~ Chọn tuần khác nhé!", "Tuần nguồn và tuần đích đang trùng nhau rồi nè~", isError = true)
            return
        }
        val srcTasks = bundle.tasks.filter { it.week == sourceWeek && it.day in selectedDays }
        if (srcTasks.isEmpty()) {
            postToast("Ara ara~ Chưa có gì ở đây cả!", "Các ngày đã chọn trong Tuần $sourceWeek chưa có công việc nào nè~", isError = true)
            return
        }
        val dstTasks = bundle.tasks.filter { it.week == targetWeek && it.day in selectedDays }
        val now = System.currentTimeMillis()
        val toDeleteIds = mutableListOf<String>()
        val toUpsert = mutableListOf<ScheduleTask>()
        var overwrittenCount = 0
        var skippedCount = 0

        srcTasks.forEachIndexed { idx, src ->
            val matching = dstTasks.filter { isDuplicateTask(src, it) }
            when (conflictMode) {
                DuplicateConflictMode.OVERWRITE -> {
                    if (matching.isNotEmpty()) {
                        overwrittenCount += matching.size
                        matching.forEach { toDeleteIds.add(it.id) }
                    }
                    toUpsert.add(
                        src.copy(
                            id = "${bundle.email}_dup_${now}_$idx",
                            week = targetWeek,
                            done = false,
                            madeUp = false,
                            steps = emptyList()
                        )
                    )
                }
                DuplicateConflictMode.SKIP -> {
                    if (matching.isNotEmpty()) {
                        skippedCount++
                    } else {
                        toUpsert.add(
                            src.copy(
                                id = "${bundle.email}_dup_${now}_$idx",
                                week = targetWeek,
                                done = false,
                                madeUp = false,
                                steps = emptyList()
                            )
                        )
                    }
                }
                DuplicateConflictMode.KEEP_BOTH -> {
                    toUpsert.add(
                        src.copy(
                            id = "${bundle.email}_dup_${now}_$idx",
                            week = targetWeek,
                            done = false,
                            madeUp = false,
                            steps = emptyList()
                        )
                    )
                }
            }
        }

        viewModelScope.launch {
            if (targetWeek > bundle.totalWeeks) {
                repository.updateProfileFields(bundle.email, totalWeeks = targetWeek)
            }
            toDeleteIds.distinct().forEach { id -> repository.deleteTask(id) }
            if (toUpsert.isNotEmpty()) {
                repository.upsertTasks(bundle.email, toUpsert)
            }
            _selectedWeek.value = targetWeek
            val detail = when (conflictMode) {
                DuplicateConflictMode.OVERWRITE -> "Đã chép ${toUpsert.size} việc (ghi đè $overwrittenCount việc trùng) sang Tuần $targetWeek nè~"
                DuplicateConflictMode.SKIP -> "Đã chép ${toUpsert.size} việc (bỏ qua $skippedCount việc trùng) sang Tuần $targetWeek nè~"
                DuplicateConflictMode.KEEP_BOTH -> "Đã chép ${toUpsert.size} việc sang Tuần $targetWeek rồi nè~"
            }
            postToast("Yattaaa! Thành công rồi!", detail)
        }
    }

    fun duplicateCurrentWeek() {
        val bundle = currentBundle.value ?: return
        val nextWeek = _selectedWeek.value + 1
        duplicateWeekAdvanced(_selectedWeek.value, nextWeek, (0..6).toSet(), DuplicateConflictMode.OVERWRITE)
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
            postToast("Yattaaa! Thành công rồi!", "${items.size} đầu việc đã được thêm vào Tuần $wk. Ganbatte!")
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
            postToast("New update desu~! Có điều mới rồi nè!", "Tiến độ Tuần $wk đã được đặt lại về 0%.")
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
        selectedDays: Set<Int> = setOf(day),
        overwriteDuplicates: Boolean = true,
        applyToMatchingInWeek: Boolean = false
    ) {
        val bundle = currentBundle.value ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safePoints = points.coerceIn(5, 500)
        val now = System.currentTimeMillis()
        val targetDays = selectedDays.ifEmpty { setOf(day) }.sorted()

        viewModelScope.launch {
            if (!existingId.isNullOrBlank()) {
                val cur = bundle.tasks.firstOrNull { it.id == existingId } ?: return@launch
                val updatedCur = cur.copy(
                    title = cleanTitle,
                    week = week,
                    day = day,
                    start = start,
                    end = end,
                    category = category,
                    priority = priority,
                    points = safePoints
                )
                val toUpsert = mutableListOf(updatedCur)
                var syncUpdated = 0
                if (applyToMatchingInWeek) {
                    val siblings = bundle.tasks.filter {
                        it.id != cur.id &&
                            it.week == cur.week &&
                            it.title.trim().equals(cur.title.trim(), ignoreCase = true) &&
                            it.start.trim() == cur.start.trim()
                    }
                    siblings.forEach { sib ->
                        toUpsert.add(
                            sib.copy(
                                title = cleanTitle,
                                start = start,
                                end = end,
                                category = category,
                                priority = priority,
                                points = safePoints
                            )
                        )
                        syncUpdated++
                    }
                }
                repository.upsertTasks(bundle.email, toUpsert)
                val msg = if (syncUpdated > 0) {
                    "Đã cập nhật \"$cleanTitle\" cùng $syncUpdated bản sao trong tuần nè~"
                } else {
                    "Công việc \"$cleanTitle\" đã được cập nhật xong xuôi."
                }
                postToast("New update desu~! Có điều mới rồi nè!", msg)
            } else {
                val toDeleteIds = mutableListOf<String>()
                val toInsert = mutableListOf<ScheduleTask>()
                var replacedCount = 0

                targetDays.forEachIndexed { idx, d ->
                    if (overwriteDuplicates) {
                        val dups = bundle.tasks.filter {
                            it.week == week &&
                                it.day == d &&
                                it.title.trim().equals(cleanTitle, ignoreCase = true) &&
                                it.start.trim() == start.trim()
                        }
                        if (dups.isNotEmpty()) {
                            replacedCount += dups.size
                            dups.forEach { toDeleteIds.add(it.id) }
                        }
                    }
                    toInsert.add(
                        ScheduleTask(
                            id = "${bundle.email}_t_${now}_$idx",
                            week = week,
                            day = d,
                            start = start,
                            end = end,
                            title = cleanTitle,
                            category = category,
                            priority = priority,
                            points = safePoints,
                            sortOrder = bundle.tasks.size + idx,
                            done = false
                        )
                    )
                }

                toDeleteIds.distinct().forEach { id -> repository.deleteTask(id) }
                repository.upsertTasks(bundle.email, toInsert)

                val daysText = if (targetDays.size == 1) {
                    DateUtils.DAY_FULL_NAMES[targetDays.first()]
                } else {
                    targetDays.joinToString(", ") { DateUtils.DAY_LABELS[it] }
                }
                val extra = if (replacedCount > 0) " (đã ghi đè $replacedCount việc trùng)" else ""
                postToast("Yattaaa! Thành công rồi!", "\"$cleanTitle\" → $daysText (Tuần $week)$extra.")
            }
            _selectedWeek.value = week
            _selectedDay.value = if (!existingId.isNullOrBlank()) day else targetDays.first()
        }
    }

    fun deleteTask(task: ScheduleTask, deleteMatchingInWeek: Boolean = false) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            val matching = if (deleteMatchingInWeek) {
                bundle.tasks.filter {
                    it.week == task.week &&
                        it.title.trim().equals(task.title.trim(), ignoreCase = true) &&
                        it.start.trim() == task.start.trim()
                }
            } else {
                listOf(task)
            }
            val deleteIds = matching.map { it.id }.toSet()
            deleteIds.forEach { id -> repository.deleteTask(id) }

            val newEarned = bundle.tasks.filter { it.id !in deleteIds && it.done }.sumOf { it.points } + bundle.focusSessionsDone * 10
            if (bundle.spentPoints > newEarned) {
                repository.updateProfileFields(bundle.email, spentPoints = newEarned)
            }
            val msg = if (deleteIds.size > 1) {
                "Đã gỡ ${deleteIds.size} việc \"${task.title}\" trong Tuần ${task.week} rồi nè~"
            } else {
                "\"${task.title}\" đã được gỡ khỏi lịch trình rồi nè."
            }
            postToast("New update desu~!", msg)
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
                postToast("Sugoiii! Cậu làm tốt lắm đó!", "Công việc của ngày trước đã được ghi nhận hoàn thành rồi nè~")
                return
            }
            val credits = getAvailableMakeupCredits(bundle)
            val dtStr = DateUtils.formatShortDate(DateUtils.getDateForWeekDay(bundle.baseMondayIso, task.week, task.day))
            if (credits < 1) {
                postToast("Ehhh?! Hình như có gì đó sai sai...", "Chưa có Lượt bù nè! Hoàn thành thêm việc hôm nay để nhận lượt cho ngày $dtStr nha~", isError = true)
                return
            }
            _pendingMakeupTask.value = task
            return
        }
        if (DateUtils.isFutureWeekDay(bundle.baseMondayIso, task.week, task.day)) {
            val dtStr = DateUtils.formatShortDate(DateUtils.getDateForWeekDay(bundle.baseMondayIso, task.week, task.day))
            val todayStr = DateUtils.formatShortDate(java.util.Date())
            postToast("Oopsie~ Thử lại lúc khác nhé!", "Gomenasai~ Việc này thuộc ngày $dtStr, chưa tới hôm nay ($todayStr) đâu nè!", isError = true)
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
                postToast("Sugoiii! Cậu làm tốt lắm đó!", "Ehehe~ Tớ tự hào về cậu đó! (+${task.points} điểm thưởng vào quỹ tích lũy)")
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
            postToast("Yattaaa! Thành công rồi!", "Mission complete! Đã dùng 1 Lượt bù cho \"${task.title}\" (+${task.points}đ).", isReward = true)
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
            postToast("Kyaa~ Cậu vừa mở khóa thành tựu mới!", "Tuần $weekNum đạt ${latest.percent}% • ${latest.emoji} ${latest.title} — Sugoiii!", isReward = true)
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
            postToast("Yattaaa! Thành công rồi!", "Đã tạo 3 bước mẫu rồi nè! Tick hoặc sắp xếp lại thoải mái nha~")
        }
    }

    fun toggleWorkflowStep(task: ScheduleTask, step: TaskStep) {
        val bundle = currentBundle.value ?: return
        val updated = step.copy(done = !step.done)
        viewModelScope.launch {
            repository.upsertStep(bundle.email, updated)
            val newSteps = task.steps.map { if (it.id == step.id) updated else it }
            if (newSteps.isNotEmpty() && newSteps.all { it.done }) {
                postToast("Mission complete! Senpai thật đỉnh! 💗", "Sugoiii! Cậu hoàn thành 100% quy trình của \"${task.title}\" rồi đó!", isReward = true)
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
            postToast(
                if (existingId != null) "New update desu~! Có điều mới rồi nè!" else "Yattaaa! Thành công rồi!",
                "${item.emoji} Mốc $safePct%: $cleanTitle đã được lưu!"
            )
        }
    }

    fun deleteMilestone(id: String) {
        val bundle = currentBundle.value ?: return
        if (bundle.milestones.size <= 1) return
        viewModelScope.launch {
            repository.deleteMilestone(id)
            postToast("New update desu~!", "Danh sách mốc thưởng đã được cập nhật rồi nè.")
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
            postToast(
                if (existing != null) "New update desu~! Có điều mới rồi nè!" else "Yattaaa! Thành công rồi!",
                "${item.emoji} $cleanTitle (${item.cost}đ) đã sẵn sàng!"
            )
        }
    }

    fun deleteCustomReward(id: String) {
        viewModelScope.launch { repository.deleteReward(id) }
    }

    fun redeemReward(reward: CustomReward) {
        val bundle = currentBundle.value ?: return
        val available = getAvailablePoints(bundle)
        if (available < reward.cost) {
            postToast("Mouu~ Hình như chưa đủ điểm rồi...", "Cậu cần thêm ${reward.cost - available}đ nữa mới đổi được món này nha. Ganbatte!", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, spentPoints = bundle.spentPoints + reward.cost)
            repository.upsertReward(bundle.email, reward.copy(redeemedCount = reward.redeemedCount + 1))
            _confettiTrigger.value += 1
            postToast("Yattaaa! Thành công rồi! 💗", "Ehehe~ Tận hưởng ${reward.emoji} ${reward.title} thôi nàooo~", isReward = true)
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
        postToast("Mission complete! Senpai thật đỉnh! 💗", "Sugoiii! Cậu hoàn thành phiên tập trung rồi (+10 điểm thưởng).", isReward = true)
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
            postToast("Oopsie~ Thử lại một lần nữa nhé!", "Hãy dán link Spotify hoặc YouTube trước khi lưu nha~", isError = true)
            return
        }
        val cleanName = name.trim().ifBlank { "Danh sách của tôi" }
        val pl = SavedPlaylist("${bundle.email}_pl_${System.currentTimeMillis()}", cleanName, cleanUrl)
        viewModelScope.launch {
            repository.upsertPlaylist(bundle.email, pl)
            postToast("Yattaaa! Thành công rồi!", "Danh sách phát \"$cleanName\" đã được thêm vào phím tắt nè~")
        }
    }

    fun deletePlaylist(id: String) {
        viewModelScope.launch { repository.deletePlaylist(id) }
    }

    // --- Theme & Wallpaper ---
    fun selectThemePreset(preset: ThemePreset) {
        val bundle = currentBundle.value ?: return
        _liveThemePreview.value = null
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

    fun previewThemeSettings(transform: (ThemeSettings) -> ThemeSettings) {
        val base = _liveThemePreview.value ?: currentBundle.value?.theme ?: return
        _liveThemePreview.value = transform(base)
    }

    fun commitThemeSettings(transform: (ThemeSettings) -> ThemeSettings) {
        val bundle = currentBundle.value ?: return
        val base = _liveThemePreview.value ?: bundle.theme
        val updated = transform(base)
        _liveThemePreview.value = null
        viewModelScope.launch { repository.updateProfileFields(bundle.email, theme = updated) }
    }

    fun updateThemeSettings(transform: (ThemeSettings) -> ThemeSettings) {
        commitThemeSettings(transform)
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
            postToast("Gomenasai~ Không đọc được ảnh này", "Oopsie~ Cậu thử chọn một ảnh khác nhé!", isError = true)
            return
        }
        val extracted = WallpaperUtils.extractThemeFromFile(path)
        _liveThemePreview.value = null
        val newTheme = bundle.theme.copy(
            customImagePath = path,
            useBundledWallpaper = false,
            customBgColorHex = null,
            accentColorHex = extracted.accentColorHex,
            autoDarkFromImage = extracted.isDark
        )
        repository.updateProfileFields(bundle.email, theme = newTheme)
        postToast("New update desu~! Có điều mới rồi nè!", toastMsg)
    }

    fun applyPickedAppIcon(uri: Uri) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            val path = WallpaperUtils.savePickedImage(getApplication(), uri, "appicon", maxDim = 256, quality = 95)
            if (path != null) {
                _liveThemePreview.value = null
                repository.updateProfileFields(
                    bundle.email,
                    theme = bundle.theme.copy(appIconImagePath = path, useBundledAppIcon = false)
                )
                postToast("New update desu~! Có điều mới rồi nè!", "Icon đầu trang mới dễ thương quá chừng luôn~")
            }
        }
    }

    suspend fun savePickedIconForPicker(uri: Uri, prefix: String): String? {
        return WallpaperUtils.savePickedImage(getApplication(), uri, prefix, maxDim = 256, quality = 95)
    }

    fun resetThemeToDefault() {
        val bundle = currentBundle.value ?: return
        _liveThemePreview.value = null
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, theme = ThemeSettings())
            postToast("New update desu~!", "Giao diện đã quay về màu nền mặc định rồi nè.")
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
        postToast("Okaeri~! Đã chuyển tài khoản!", "Chào mừng hồ sơ $cleanEmail quay lại nè~")
    }

    fun logoutToGuest() {
        viewModelScope.launch {
            repository.setActiveProfileEmail("")
            postToast("New update desu~!", "Đã chuyển về chế độ Khách rồi nha~")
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
            postToast("Oopsie~ Thử lại một lần nữa nhé!", "Mật khẩu cần ít nhất 4 ký tự hoặc 4 chữ số nha~", isError = true)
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
            postToast("Yattaaa! Thành công rồi!", "Khóa bảo mật cho tài khoản này đã được bật an toàn rồi nè~")
        }
    }

    fun updateLockOnLoad(lockOnLoad: Boolean) {
        val bundle = currentBundle.value ?: return
        viewModelScope.launch {
            repository.updateProfileFields(bundle.email, security = bundle.security.copy(lockOnLoad = lockOnLoad))
            postToast(
                "New update desu~! Có điều mới rồi nè!",
                if (lockOnLoad) "Từ giờ tớ sẽ hỏi mật khẩu khi mở lại ứng dụng nha." else "Đã tắt khóa tự động khi mở ứng dụng rồi nè."
            )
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
            postToast("New update desu~!", "Tài khoản không còn yêu cầu mật khẩu nữa nha.")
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
            postToast("Okaeri~ Chế độ Khách!", "Cậu đang tạm dùng chế độ Khách nè~")
        }
    }

    // --- Backup, ICS & TGBSYNC ---
    fun buildIcsText(): String? {
        val bundle = currentBundle.value ?: return null
        val wk = _selectedWeek.value
        if (bundle.tasks.none { it.week == wk }) {
            postToast("Ara ara~ Chưa có gì ở đây cả!", "Tuần này chưa có công việc nào để xuất file đâu nè~", isError = true)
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
                postToast("Yattaaa! Thành công rồi!", "Toàn bộ lịch trình và phần thưởng đã được khôi phục nè~")
            } catch (_: Exception) {
                postToast("Ehhh?! Hình như có gì đó sai sai...", "Gomenasai~ File này không phải sao lưu JSON hợp lệ rồi.", isError = true)
            }
        }
    }

    fun buildTgbSyncText(verifiedPassword: String?): String? {
        val bundle = currentBundle.value ?: return null
        return try {
            BackupSyncManager.buildTgbSyncPackage(bundle, verifiedPassword)
        } catch (_: Exception) {
            postToast("Naniii?! Có lỗi xảy ra rồi!", "Mouu~ Tớ bị trục trặc khi đóng gói dữ liệu mất rồi...", isError = true)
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
                    "Yattaaa! Thành công rồi!",
                    if (targetEmail.isNotEmpty()) "Đã khôi phục toàn bộ dữ liệu & giao diện cho $targetEmail nè~"
                    else "Đã khôi phục dữ liệu từ thiết bị khác rồi nè~"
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
