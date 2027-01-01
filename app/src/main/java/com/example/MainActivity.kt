package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AssistantScheduleContext
import com.example.ai.configureAppCheck
import com.example.model.AppLayoutMode
import com.example.model.CustomReward
import com.example.model.MainTab
import com.example.model.Milestone
import com.example.model.ScheduleTask
import com.example.model.ScheduleViewMode
import com.example.model.ThemeSettings
import com.example.notifications.NotificationHelper
import com.example.ui.components.AppWallpaperBackdrop
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.EmojiOrImageIcon
import com.example.ui.components.GlassCard
import com.example.ui.components.ToastBanner
import com.example.ui.modals.AccountProfileDialog
import com.example.ui.modals.AssistantDialog
import com.example.ui.modals.ConfirmMakeupDialog
import com.example.ui.modals.ConfirmResetWeekDialog
import com.example.ui.modals.DuplicateWeekDialog
import com.example.ui.modals.FocusTimerDialog
import com.example.ui.modals.MilestoneEditorDialog
import com.example.ui.modals.MiniFloatingControlBar
import com.example.ui.modals.NotificationSettingsDialog
import com.example.ui.modals.OptimizeWallpaperDialog
import com.example.ui.modals.RewardEditorDialog
import com.example.ui.modals.SecurityPinDialog
import com.example.ui.modals.ShortcutsDialog
import com.example.ui.modals.SoundStudioDialog
import com.example.ui.modals.TaskEditorDialog
import com.example.ui.modals.TemplatesDialog
import com.example.ui.modals.ThemeCustomizationDialog
import com.example.ui.modals.ToolsBackupDialog
import com.example.ui.modals.WrappedStoryDialog
import com.example.ui.screens.ProgressSection
import com.example.ui.screens.RewardsSection
import com.example.ui.screens.ScheduleSection
import com.example.ui.screens.WeekStripCard
import com.example.ui.screens.WorkflowSection
import com.example.ui.theme.AmberReward
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppThemeTokens
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.ThoiGianBieuTheme
import com.example.ui.theme.VioletBonus
import com.example.viewmodel.AssistantViewModel
import com.example.viewmodel.FocusTimerState
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        enableHighestRefreshRate()
        setContent {
            val viewModel: MainViewModel = viewModel()
            ThoiGianBieuRoot(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        enableHighestRefreshRate()
    }

    private fun enableHighestRefreshRate() {
        try {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val activeMode = currentDisplay.mode ?: return
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate } ?: return
            val attrs = window.attributes
            if (attrs.preferredDisplayModeId != bestMode.modeId || attrs.preferredRefreshRate != bestMode.refreshRate) {
                attrs.preferredDisplayModeId = bestMode.modeId
                attrs.preferredRefreshRate = bestMode.refreshRate
                window.attributes = attrs
            }
        } catch (_: Throwable) {
        }
    }
}

@Composable
private fun ThoiGianBieuRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bundle by viewModel.currentBundle.collectAsStateWithLifecycle()
    val themeSettings by viewModel.effectiveThemeSettings.collectAsStateWithLifecycle()
    val profileMetrics by viewModel.profileMetrics.collectAsStateWithLifecycle()
    val nowHHMM by viewModel.nowHHMM.collectAsStateWithLifecycle()
    val activeEmail by viewModel.activeEmail.collectAsStateWithLifecycle()
    val savedEmails by viewModel.savedEmails.collectAsStateWithLifecycle()
    val selectedWeek by viewModel.selectedWeek.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val chartMode by viewModel.chartMode.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchAllWeek by viewModel.searchAllWeek.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val confettiTrigger by viewModel.confettiTrigger.collectAsStateWithLifecycle()
    val focusRunning by remember(viewModel) {
        viewModel.focusState.map { it.isRunning }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val ambientPlaying by viewModel.ambientPlaying.collectAsStateWithLifecycle()
    val ambientType by viewModel.ambientType.collectAsStateWithLifecycle()
    val ambientVolume by viewModel.ambientVolume.collectAsStateWithLifecycle()
    val ambientTone by viewModel.ambientTone.collectAsStateWithLifecycle()
    val workflowTaskId by viewModel.workflowTaskId.collectAsStateWithLifecycle()
    val workflowWeekFilter by viewModel.workflowWeekFilter.collectAsStateWithLifecycle()
    val startupLockEmail by viewModel.startupLockEmail.collectAsStateWithLifecycle()
    val pendingAccountSwitch by viewModel.pendingAccountSwitch.collectAsStateWithLifecycle()
    val pendingMakeupTask by viewModel.pendingMakeupTask.collectAsStateWithLifecycle()
    val autoShowWrappedMonth by viewModel.autoShowWrappedMonth.collectAsStateWithLifecycle()
    val savedLayoutMode by viewModel.savedLayoutMode.collectAsStateWithLifecycle()
    val shortcutsEnabled by viewModel.shortcutsEnabled.collectAsStateWithLifecycle()
    val shortcutBindings by viewModel.shortcutBindings.collectAsStateWithLifecycle()
    val pendingWallpaperPrompt by viewModel.pendingWallpaperPrompt.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val hasPromptedNotif by viewModel.hasPromptedNotificationPermission.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        viewModel.markNotificationPermissionPrompted()
        if (granted) {
            viewModel.rescheduleNotificationsNow()
            viewModel.postToast("Yattaaa! Thành công rồi!", "Từ giờ tớ sẽ nhắc cậu đúng giờ và giữ Streak kể cả khi thoát app nha~")
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = NotificationHelper.hasNotificationPermission(context)
                if (grantedNow != hasNotificationPermission) {
                    hasNotificationPermission = grantedNow
                    if (grantedNow) viewModel.rescheduleNotificationsNow()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPromptedNotif) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPromptedNotif && !hasNotificationPermission) {
            viewModel.markNotificationPermissionPrompted()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Dialog states
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<ScheduleTask?>(null) }
    var taskDialogInitialDay by remember { mutableStateOf(selectedDay) }

    var showMilestoneDialog by remember { mutableStateOf(false) }
    var editingMilestone by remember { mutableStateOf<Milestone?>(null) }

    var showRewardDialog by remember { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<CustomReward?>(null) }

    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showDuplicateWeekDialog by remember { mutableStateOf(false) }
    var showResetWeekDialog by remember { mutableStateOf(false) }
    var showFocusDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showWrappedDialog by remember { mutableStateOf(false) }
    var wrappedDemoInitial by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showToolsDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showAssistantDialog by remember { mutableStateOf(false) }
    val assistantViewModel: AssistantViewModel = viewModel()

    LaunchedEffect(autoShowWrappedMonth) {
        if (autoShowWrappedMonth) {
            wrappedDemoInitial = false
            showWrappedDialog = true
            viewModel.consumeAutoWrappedFlag()
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val mainScrollState = rememberScrollState()

    var progressY by remember { mutableIntStateOf(0) }
    var scheduleY by remember { mutableIntStateOf(0) }
    var rewardsY by remember { mutableIntStateOf(0) }

    val anyDialogOpen = showTaskDialog ||
        showMilestoneDialog ||
        showRewardDialog ||
        showTemplatesDialog ||
        showDuplicateWeekDialog ||
        showResetWeekDialog ||
        showFocusDialog ||
        showSoundDialog ||
        showWrappedDialog ||
        showThemeDialog ||
        showToolsDialog ||
        showAccountDialog ||
        showShortcutsDialog ||
        showNotificationsDialog ||
        showAssistantDialog ||
        pendingMakeupTask != null ||
        pendingWallpaperPrompt != null ||
        startupLockEmail != null ||
        pendingAccountSwitch != null

    fun closeTopOverlay(): Boolean {
        return when {
            pendingWallpaperPrompt != null -> { viewModel.dismissWallpaperPrompt(); true }
            showAssistantDialog -> { showAssistantDialog = false; true }
            showNotificationsDialog -> { showNotificationsDialog = false; true }
            showShortcutsDialog -> { showShortcutsDialog = false; true }
            showTaskDialog -> { showTaskDialog = false; true }
            showMilestoneDialog -> { showMilestoneDialog = false; true }
            showRewardDialog -> { showRewardDialog = false; true }
            showTemplatesDialog -> { showTemplatesDialog = false; true }
            showDuplicateWeekDialog -> { showDuplicateWeekDialog = false; true }
            showResetWeekDialog -> { showResetWeekDialog = false; true }
            pendingMakeupTask != null -> { viewModel.dismissMakeupDialog(); true }
            showFocusDialog -> { showFocusDialog = false; true }
            showSoundDialog -> { showSoundDialog = false; true }
            showWrappedDialog -> { showWrappedDialog = false; true }
            showThemeDialog -> { showThemeDialog = false; true }
            showToolsDialog -> { showToolsDialog = false; true }
            showAccountDialog -> { showAccountDialog = false; true }
            drawerState.isOpen -> { scope.launch { drawerState.close() }; true }
            else -> false
        }
    }

    BackHandler(enabled = drawerState.isOpen || currentTab != MainTab.SCHEDULE) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.selectTab(MainTab.SCHEDULE)
        }
    }

    ThoiGianBieuTheme(themeSettings = themeSettings) {
        val rootTokens = LocalAppThemeTokens.current
        val activity = LocalContext.current as? ComponentActivity
        LaunchedEffect(rootTokens.isBackdropDark, showAssistantDialog, activity) {
            val useDarkBars = rootTokens.isBackdropDark || showAssistantDialog
            activity?.enableEdgeToEdge(
                statusBarStyle = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                },
                navigationBarStyle = if (useDarkBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                        return@onPreviewKeyEvent closeTopOverlay()
                    }
                    false
                }
                .onKeyEvent { ev ->
                    if (!shortcutsEnabled || anyDialogOpen || drawerState.isOpen) return@onKeyEvent false
                    if (ev.type != KeyEventType.KeyDown || ev.isCtrlPressed || ev.isMetaPressed || ev.isAltPressed) {
                        return@onKeyEvent false
                    }
                    val pressed = keyToShortcutString(ev.key) ?: return@onKeyEvent false
                    when (pressed) {
                        shortcutBindings.newTask -> {
                            editingTask = null
                            taskDialogInitialDay = selectedDay
                            showTaskDialog = true
                            true
                        }
                        shortcutBindings.search -> {
                            viewModel.selectTab(MainTab.SCHEDULE)
                            true
                        }
                        shortcutBindings.focusTimer -> {
                            showFocusDialog = true
                            true
                        }
                        shortcutBindings.soundModal -> {
                            showSoundDialog = true
                            true
                        }
                        shortcutBindings.toggleView -> {
                            viewModel.setViewMode(
                                if (viewMode == ScheduleViewMode.DAY) ScheduleViewMode.WEEK_GRID else ScheduleViewMode.DAY
                            )
                            true
                        }
                        shortcutBindings.themeModal -> {
                            showThemeDialog = true
                            true
                        }
                        shortcutBindings.pauseTimer -> {
                            viewModel.toggleFocusRunning()
                            true
                        }
                        else -> false
                    }
                }
        ) {
            AppWallpaperBackdrop(themeSettings = themeSettings)

            if (bundle == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Chờ tớ một chút ne~",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            } else {
                val activeBundle = bundle!!
                val tokens = LocalAppThemeTokens.current
                val weekStats = remember(profileMetrics, selectedWeek) { profileMetrics.weekStats(selectedWeek) }
                val overallPercent = profileMetrics.overallPercent
                val availablePoints = profileMetrics.availablePoints
                val streakDays = profileMetrics.streakDays
                val makeupCredits = profileMetrics.makeupCredits
                val badges = profileMetrics.badges
                val getWeekStatsCallback: (Int) -> com.example.viewmodel.WeekStats = remember(profileMetrics) {
                    { w -> profileMetrics.weekStats(w) }
                }
                val getDayStatsCallback: (Int, Int) -> com.example.viewmodel.DayStats = remember(profileMetrics) {
                    { w, d -> profileMetrics.dayStats(w, d) }
                }
                val isTaskLiveCallback: (ScheduleTask) -> Boolean = remember(activeBundle, nowHHMM) {
                    { t -> viewModel.isTaskHappeningNow(activeBundle, t, nowHHMM) }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val activeLayoutMode = savedLayoutMode ?: if (maxWidth < 840.dp) AppLayoutMode.MOBILE else AppLayoutMode.DESKTOP
                    val isMobileLayout = activeLayoutMode == AppLayoutMode.MOBILE
                    val isDesktopWide = activeLayoutMode == AppLayoutMode.DESKTOP && maxWidth >= 840.dp
                    val isCompactWidth = maxWidth < 520.dp

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            LeftToolDrawer(
                                themeSettings = themeSettings,
                                currentTab = currentTab,
                                activeLayoutMode = activeLayoutMode,
                                ambientPlaying = ambientPlaying,
                                onClose = { scope.launch { drawerState.close() } },
                                onSetLayoutMode = { mode ->
                                    viewModel.setLayoutMode(mode)
                                    scope.launch { drawerState.close() }
                                },
                                onNavigateTab = { tab ->
                                    if (!isMobileLayout && tab != MainTab.WORKFLOW) {
                                        viewModel.selectTab(MainTab.SCHEDULE)
                                        scope.launch {
                                            drawerState.close()
                                            val targetY = when (tab) {
                                                MainTab.PROGRESS -> progressY
                                                MainTab.REWARDS -> rewardsY
                                                else -> scheduleY
                                            }
                                            if (targetY > 0) {
                                                mainScrollState.animateScrollTo(targetY)
                                            }
                                        }
                                    } else {
                                        viewModel.selectTab(tab)
                                        scope.launch { drawerState.close() }
                                    }
                                },
                                onOpenAssistant = {
                                    showAssistantDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenFocus = {
                                    showFocusDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenSound = {
                                    showSoundDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenWrapped = {
                                    wrappedDemoInitial = false
                                    showWrappedDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenTheme = {
                                    showThemeDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenNotifications = {
                                    showNotificationsDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenTools = {
                                    showToolsDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenShortcuts = {
                                    showShortcutsDialog = true
                                    scope.launch { drawerState.close() }
                                },
                                onOpenResetWeek = {
                                    showResetWeekDialog = true
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Scaffold(
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                topBar = {
                                    TopAppHeader(
                                        activeEmail = activeEmail,
                                        clockFlow = viewModel.clockText,
                                        themeSettings = themeSettings,
                                        activeLayoutMode = activeLayoutMode,
                                        isCompactWidth = isCompactWidth,
                                        notificationsActive = hasNotificationPermission && notificationSettings.notificationsEnabled,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenAssistant = { showAssistantDialog = true },
                                        onOpenTheme = { showThemeDialog = true },
                                        onOpenNotifications = { showNotificationsDialog = true },
                                        onSelectLayoutMode = { viewModel.setLayoutMode(it) },
                                        onOpenAccount = { showAccountDialog = true },
                                        onQuickAddTask = {
                                            editingTask = null
                                            taskDialogInitialDay = selectedDay
                                            showTaskDialog = true
                                        }
                                    )
                                },
                                bottomBar = {
                                    if (isMobileLayout) {
                                        MobileBottomNavBar(
                                            currentTab = currentTab,
                                            ambientPlaying = ambientPlaying,
                                            focusRunning = focusRunning,
                                            onSelectTab = { viewModel.selectTab(it) },
                                            onOpenFocus = { showFocusDialog = true },
                                            onOpenSound = { showSoundDialog = true }
                                        )
                                    }
                                },
                                floatingActionButton = {
                                    if (isMobileLayout && currentTab != MainTab.WORKFLOW) {
                                        FloatingActionButton(
                                            onClick = {
                                                editingTask = null
                                                taskDialogInitialDay = selectedDay
                                                showTaskDialog = true
                                            },
                                            containerColor = tokens.accentPrimary,
                                            contentColor = tokens.onAccent,
                                            shape = CircleShape,
                                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                                            modifier = Modifier
                                                .size(56.dp)
                                                .testTag("add_task_fab")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Thêm công việc mới", modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 1280.dp)
                                            .verticalScroll(mainScrollState)
                                            .padding(horizontal = if (isCompactWidth) 10.dp else 16.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        if (currentTab != MainTab.WORKFLOW) {
                                            WeekStripCard(
                                                bundle = activeBundle,
                                                selectedWeek = selectedWeek,
                                                viewMode = viewMode,
                                                getWeekStats = getWeekStatsCallback,
                                                onSelectWeek = { viewModel.selectWeek(it) },
                                                onJumpToTodayWeek = { viewModel.jumpToTodayWeek() },
                                                onAddWeek = { viewModel.addWeek() },
                                                onDuplicateWeek = { showDuplicateWeekDialog = true },
                                                onOpenTemplates = { showTemplatesDialog = true },
                                                onChangeViewMode = { viewModel.setViewMode(it) }
                                            )
                                        }

                                        val contentTarget = when {
                                            currentTab == MainTab.WORKFLOW -> "WORKFLOW"
                                            !isMobileLayout -> "DESKTOP_HOME"
                                            else -> currentTab.name
                                        }
                                        AnimatedContent(
                                            targetState = contentTarget,
                                            transitionSpec = {
                                                (fadeIn(tween(180)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 32 })
                                                    .togetherWith(fadeOut(tween(120)))
                                                    .using(SizeTransform(clip = false))
                                            },
                                            label = "main_tab_transition"
                                        ) { targetKey ->
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                when (targetKey) {
                                                    "WORKFLOW" -> {
                                                        WorkflowSection(
                                                            bundle = activeBundle,
                                                            weekFilter = workflowWeekFilter,
                                                            selectedTaskId = workflowTaskId,
                                                            onBackToSchedule = { viewModel.selectTab(MainTab.SCHEDULE) },
                                                            onWeekFilterChange = { viewModel.setWorkflowWeekFilter(it) },
                                                            onSelectTask = { viewModel.selectWorkflowTask(it) },
                                                            onAddStep = { tid, title -> viewModel.addWorkflowStep(tid, title) },
                                                            onAddQuickThreeSteps = { tid -> viewModel.addQuickThreeSteps(tid) },
                                                            onToggleStep = { t, st -> viewModel.toggleWorkflowStep(t, st) },
                                                            onMoveStep = { t, st, dir -> viewModel.moveWorkflowStep(t, st, dir) },
                                                            onDeleteStep = { sid -> viewModel.deleteWorkflowStep(sid) }
                                                        )
                                                    }
                                                    "DESKTOP_HOME" -> {
                                                // Desktop (PC) View matching HTML: Progress row (7:5 on wide), then Schedule (8:4 on wide) + Rewards
                                                Box(
                                                    modifier = Modifier.onGloballyPositioned { coords ->
                                                        progressY = coords.positionInParent().y.roundToInt()
                                                    }
                                                ) {
                                                    ProgressSection(
                                                        bundle = activeBundle,
                                                        selectedWeek = selectedWeek,
                                                        selectedDay = selectedDay,
                                                        chartMode = chartMode,
                                                        weekStats = weekStats,
                                                        overallPercent = overallPercent,
                                                        availablePoints = availablePoints,
                                                        streakDays = streakDays,
                                                        makeupCredits = makeupCredits,
                                                        getWeekStats = getWeekStatsCallback,
                                                        getDayStats = getDayStatsCallback,
                                                        onChartModeChange = { viewModel.setChartMode(it) },
                                                        isDesktopWide = isDesktopWide
                                                    )
                                                }

                                                if (isDesktopWide) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(8f)
                                                                .onGloballyPositioned { coords ->
                                                                    scheduleY = coords.positionInParent().y.roundToInt()
                                                                }
                                                        ) {
                                                            ScheduleSection(
                                                                bundle = activeBundle,
                                                                selectedWeek = selectedWeek,
                                                                selectedDay = selectedDay,
                                                                viewMode = viewMode,
                                                                statusFilter = statusFilter,
                                                                categoryFilter = categoryFilter,
                                                                searchQuery = searchQuery,
                                                                searchAllWeek = searchAllWeek,
                                                                getDayStats = getDayStatsCallback,
                                                                isTaskLive = isTaskLiveCallback,
                                                                onSelectDay = { viewModel.selectDay(it) },
                                                                onSearchChange = { viewModel.setSearchQuery(it) },
                                                                onSearchAllWeekChange = { viewModel.setSearchAllWeek(it) },
                                                                onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                                                                onStatusFilterChange = { viewModel.setStatusFilter(it) },
                                                                onToggleTask = { viewModel.onToggleTaskClicked(it) },
                                                                onOpenWorkflow = { viewModel.openWorkflowForTask(it) },
                                                                onOpenFocus = { t ->
                                                                    viewModel.prepareFocusForTask(t.title)
                                                                    showFocusDialog = true
                                                                },
                                                                onEditTask = { t ->
                                                                    editingTask = t
                                                                    taskDialogInitialDay = t.day
                                                                    showTaskDialog = true
                                                                },
                                                                onDeleteTask = { viewModel.deleteTask(it) },
                                                                onMoveTask = { t, dir -> viewModel.moveTaskOrder(t, dir) },
                                                                onQuickAddForDay = { d ->
                                                                    editingTask = null
                                                                    taskDialogInitialDay = d
                                                                    showTaskDialog = true
                                                                }
                                                            )
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(4f)
                                                                .onGloballyPositioned { coords ->
                                                                    rewardsY = coords.positionInParent().y.roundToInt()
                                                                }
                                                        ) {
                                                            RewardsSection(
                                                                bundle = activeBundle,
                                                                weekStats = weekStats,
                                                                availablePoints = availablePoints,
                                                                badges = badges,
                                                                onAddMilestone = {
                                                                    editingMilestone = null
                                                                    showMilestoneDialog = true
                                                                },
                                                                onEditMilestone = { m ->
                                                                    editingMilestone = m
                                                                    showMilestoneDialog = true
                                                                },
                                                                onAddReward = {
                                                                    editingReward = null
                                                                    showRewardDialog = true
                                                                },
                                                                onEditReward = { r ->
                                                                    editingReward = r
                                                                    showRewardDialog = true
                                                                },
                                                                onDeleteReward = { r -> viewModel.deleteCustomReward(r.id) },
                                                                onRedeemReward = { r -> viewModel.redeemReward(r) }
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier.onGloballyPositioned { coords ->
                                                            scheduleY = coords.positionInParent().y.roundToInt()
                                                        }
                                                    ) {
                                                        ScheduleSection(
                                                            bundle = activeBundle,
                                                            selectedWeek = selectedWeek,
                                                            selectedDay = selectedDay,
                                                            viewMode = viewMode,
                                                            statusFilter = statusFilter,
                                                            categoryFilter = categoryFilter,
                                                            searchQuery = searchQuery,
                                                            searchAllWeek = searchAllWeek,
                                                            getDayStats = getDayStatsCallback,
                                                            isTaskLive = isTaskLiveCallback,
                                                            onSelectDay = { viewModel.selectDay(it) },
                                                            onSearchChange = { viewModel.setSearchQuery(it) },
                                                            onSearchAllWeekChange = { viewModel.setSearchAllWeek(it) },
                                                            onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                                                            onStatusFilterChange = { viewModel.setStatusFilter(it) },
                                                            onToggleTask = { viewModel.onToggleTaskClicked(it) },
                                                            onOpenWorkflow = { viewModel.openWorkflowForTask(it) },
                                                            onOpenFocus = { t ->
                                                                viewModel.prepareFocusForTask(t.title)
                                                                showFocusDialog = true
                                                            },
                                                            onEditTask = { t ->
                                                                editingTask = t
                                                                taskDialogInitialDay = t.day
                                                                showTaskDialog = true
                                                            },
                                                            onDeleteTask = { viewModel.deleteTask(it) },
                                                            onMoveTask = { t, dir -> viewModel.moveTaskOrder(t, dir) },
                                                            onQuickAddForDay = { d ->
                                                                editingTask = null
                                                                taskDialogInitialDay = d
                                                                showTaskDialog = true
                                                            }
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier.onGloballyPositioned { coords ->
                                                            rewardsY = coords.positionInParent().y.roundToInt()
                                                        }
                                                    ) {
                                                        RewardsSection(
                                                            bundle = activeBundle,
                                                            weekStats = weekStats,
                                                            availablePoints = availablePoints,
                                                            badges = badges,
                                                            onAddMilestone = {
                                                                editingMilestone = null
                                                                showMilestoneDialog = true
                                                            },
                                                            onEditMilestone = { m ->
                                                                editingMilestone = m
                                                                showMilestoneDialog = true
                                                            },
                                                            onAddReward = {
                                                                editingReward = null
                                                                showRewardDialog = true
                                                            },
                                                            onEditReward = { r ->
                                                                editingReward = r
                                                                showRewardDialog = true
                                                            },
                                                            onDeleteReward = { r -> viewModel.deleteCustomReward(r.id) },
                                                            onRedeemReward = { r -> viewModel.redeemReward(r) }
                                                        )
                                                    }
                                                }
                                            }
                                                    "SCHEDULE" -> {
                                                ScheduleSection(
                                                    bundle = activeBundle,
                                                    selectedWeek = selectedWeek,
                                                    selectedDay = selectedDay,
                                                    viewMode = viewMode,
                                                    statusFilter = statusFilter,
                                                    categoryFilter = categoryFilter,
                                                    searchQuery = searchQuery,
                                                    searchAllWeek = searchAllWeek,
                                                    getDayStats = getDayStatsCallback,
                                                    isTaskLive = isTaskLiveCallback,
                                                    onSelectDay = { viewModel.selectDay(it) },
                                                    onSearchChange = { viewModel.setSearchQuery(it) },
                                                    onSearchAllWeekChange = { viewModel.setSearchAllWeek(it) },
                                                    onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                                                    onStatusFilterChange = { viewModel.setStatusFilter(it) },
                                                    onToggleTask = { viewModel.onToggleTaskClicked(it) },
                                                    onOpenWorkflow = { viewModel.openWorkflowForTask(it) },
                                                    onOpenFocus = { t ->
                                                        viewModel.prepareFocusForTask(t.title)
                                                        showFocusDialog = true
                                                    },
                                                    onEditTask = { t ->
                                                        editingTask = t
                                                        taskDialogInitialDay = t.day
                                                        showTaskDialog = true
                                                    },
                                                    onDeleteTask = { viewModel.deleteTask(it) },
                                                    onMoveTask = { t, dir -> viewModel.moveTaskOrder(t, dir) },
                                                    onQuickAddForDay = { d ->
                                                        editingTask = null
                                                        taskDialogInitialDay = d
                                                        showTaskDialog = true
                                                    }
                                                )
                                            }
                                                    "PROGRESS" -> {
                                                ProgressSection(
                                                    bundle = activeBundle,
                                                    selectedWeek = selectedWeek,
                                                    selectedDay = selectedDay,
                                                    chartMode = chartMode,
                                                    weekStats = weekStats,
                                                    overallPercent = overallPercent,
                                                    availablePoints = availablePoints,
                                                    streakDays = streakDays,
                                                    makeupCredits = makeupCredits,
                                                    getWeekStats = getWeekStatsCallback,
                                                    getDayStats = getDayStatsCallback,
                                                    onChartModeChange = { viewModel.setChartMode(it) },
                                                    isDesktopWide = false
                                                )
                                            }
                                                    "REWARDS" -> {
                                                RewardsSection(
                                                    bundle = activeBundle,
                                                    weekStats = weekStats,
                                                    availablePoints = availablePoints,
                                                    badges = badges,
                                                    onAddMilestone = {
                                                        editingMilestone = null
                                                        showMilestoneDialog = true
                                                    },
                                                    onEditMilestone = { m ->
                                                        editingMilestone = m
                                                        showMilestoneDialog = true
                                                    },
                                                    onAddReward = {
                                                        editingReward = null
                                                        showRewardDialog = true
                                                    },
                                                    onEditReward = { r ->
                                                        editingReward = r
                                                        showRewardDialog = true
                                                    },
                                                    onDeleteReward = { r -> viewModel.deleteCustomReward(r.id) },
                                                    onRedeemReward = { r -> viewModel.redeemReward(r) }
                                                )
                                                    }
                                                }
                                            }
                                        }

                                        // Scroll buffer above bottom bar / FAB / MiniFloatingControlBar
                                        Spacer(Modifier.height(92.dp))
                                    }
                                }
                            }

                            // Mini Floating Focus & Sound Control Bar (isolated StateFlow collection)
                            MiniFloatingControlBarHost(
                                focusFlow = viewModel.focusState,
                                ambientPlaying = ambientPlaying,
                                onOpenFocus = { showFocusDialog = true },
                                onToggleFocus = { viewModel.toggleFocusRunning() },
                                onToggleAmbient = { viewModel.toggleAmbientPlayback() },
                                onOpenSound = { showSoundDialog = true },
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .navigationBarsPadding()
                                    .padding(
                                        start = 14.dp,
                                        end = if (isMobileLayout) 84.dp else 16.dp,
                                        bottom = if (isMobileLayout) 78.dp else 16.dp
                                    )
                            )
                        }
                    }
                }

                // Dialogs
                if (showTaskDialog) {
                    val matchingCountInWeek = remember(editingTask, activeBundle.tasks) {
                        val ed = editingTask
                        if (ed == null) 0
                        else activeBundle.tasks.count {
                            it.id != ed.id &&
                                it.week == ed.week &&
                                it.title.trim().equals(ed.title.trim(), ignoreCase = true) &&
                                it.start.trim() == ed.start.trim()
                        }
                    }
                    TaskEditorDialog(
                        editingTask = editingTask,
                        matchingCountInWeek = matchingCountInWeek,
                        totalWeeks = activeBundle.totalWeeks,
                        baseMondayIso = activeBundle.baseMondayIso,
                        initialWeek = selectedWeek,
                        initialDay = taskDialogInitialDay,
                        onDismiss = { showTaskDialog = false },
                        onDelete = { task, deleteMatching ->
                            viewModel.deleteTask(task, deleteMatching)
                        },
                        onSave = { id, title, wk, d, start, end, cat, prio, pts, days, overwrite, applyMatching ->
                            viewModel.saveTask(
                                existingId = id,
                                title = title,
                                week = wk,
                                day = d,
                                start = start,
                                end = end,
                                category = cat,
                                priority = prio,
                                points = pts,
                                selectedDays = days,
                                overwriteDuplicates = overwrite,
                                applyToMatchingInWeek = applyMatching
                            )
                        }
                    )
                }

                if (showMilestoneDialog) {
                    MilestoneEditorDialog(
                        editingMilestone = editingMilestone,
                        canDelete = activeBundle.milestones.size > 1,
                        onPickCustomIcon = { uri -> viewModel.savePickedIconForPicker(uri, "milestone") },
                        onDismiss = { showMilestoneDialog = false },
                        onSave = { id, pct, em, path, title, desc, tip ->
                            viewModel.saveMilestone(id, pct, em, path, title, desc, tip)
                        },
                        onDelete = { id -> viewModel.deleteMilestone(id) }
                    )
                }

                if (showRewardDialog) {
                    RewardEditorDialog(
                        editingReward = editingReward,
                        onPickCustomIcon = { uri -> viewModel.savePickedIconForPicker(uri, "reward") },
                        onDismiss = { showRewardDialog = false },
                        onSave = { id, em, path, title, desc, cost ->
                            viewModel.saveCustomReward(id, em, path, title, desc, cost)
                        }
                    )
                }

                if (showTemplatesDialog) {
                    TemplatesDialog(
                        selectedWeek = selectedWeek,
                        onDismiss = { showTemplatesDialog = false },
                        onApplyTemplate = { key -> viewModel.applyScheduleTemplate(key) }
                    )
                }

                if (showDuplicateWeekDialog) {
                    DuplicateWeekDialog(
                        sourceWeekInitial = selectedWeek,
                        totalWeeks = activeBundle.totalWeeks,
                        tasksInWeek = { w -> activeBundle.tasks.filter { it.week == w } },
                        onPreview = { src, dst, days, mode ->
                            viewModel.previewDuplicateWeek(activeBundle, src, dst, days, mode)
                        },
                        onConfirm = { src, dst, days, mode ->
                            viewModel.duplicateWeekAdvanced(src, dst, days, mode)
                        },
                        onDismiss = { showDuplicateWeekDialog = false }
                    )
                }

                if (showResetWeekDialog) {
                    ConfirmResetWeekDialog(
                        selectedWeek = selectedWeek,
                        onDismiss = { showResetWeekDialog = false },
                        onConfirm = { viewModel.resetSelectedWeek() }
                    )
                }

                pendingMakeupTask?.let { task ->
                    ConfirmMakeupDialog(
                        task = task,
                        baseMondayIso = activeBundle.baseMondayIso,
                        availableCredits = makeupCredits,
                        onDismiss = { viewModel.dismissMakeupDialog() },
                        onConfirm = { viewModel.confirmMakeupTask() }
                    )
                }

                if (showFocusDialog) {
                    val dialogFocusState by viewModel.focusState.collectAsStateWithLifecycle()
                    FocusTimerDialog(
                        focusState = dialogFocusState,
                        onDismiss = { showFocusDialog = false },
                        onSelectPresetMinutes = { viewModel.setFocusPresetMinutes(it) },
                        onToggleRunning = { viewModel.toggleFocusRunning() },
                        onReset = { viewModel.resetFocusTimer() },
                        onToggleBell = { viewModel.toggleFocusBell(it) },
                        onCompleteNow = { viewModel.completeFocusSession() },
                        onJumpToSound = {
                            showFocusDialog = false
                            showSoundDialog = true
                        }
                    )
                }

                if (showSoundDialog) {
                    SoundStudioDialog(
                        ambientPlaying = ambientPlaying,
                        ambientType = ambientType,
                        ambientVolume = ambientVolume,
                        ambientTone = ambientTone,
                        savedPlaylists = activeBundle.savedPlaylists,
                        onDismiss = { showSoundDialog = false },
                        onToggleAmbient = { viewModel.toggleAmbientPlayback() },
                        onSelectType = { viewModel.setAmbientType(it) },
                        onVolumeChange = { viewModel.setAmbientVolume(it) },
                        onToneChange = { viewModel.setAmbientTone(it) },
                        onSavePlaylist = { name, url -> viewModel.savePlaylist(name, url) },
                        onDeletePlaylist = { id -> viewModel.deletePlaylist(id) },
                        onInvalidUrl = {
                            viewModel.postToast("Ehhh?! Hình như có gì đó sai sai...", "Link chưa hợp lệ rồi, nhớ bắt đầu bằng https://... nha~", isError = true)
                        }
                    )
                }

                if (showWrappedDialog) {
                    WrappedStoryDialog(
                        initialDemo = wrappedDemoInitial,
                        getPeriodOptions = { mode -> viewModel.getWrappedPeriodOptions(activeBundle, mode) },
                        computeStats = { mode, key, demo -> viewModel.computeWrappedStats(activeBundle, mode, key, demo) },
                        onFireConfetti = { viewModel.postToast("Ehehe~ Tớ tự hào về cậu đó! 💗", "Một ngày bình thường nhưng vẫn có những điều tuyệt vời đang chờ đón!", isReward = true) },
                        onDismiss = { showWrappedDialog = false }
                    )
                }

                if (showThemeDialog) {
                    ThemeCustomizationDialog(
                        activeEmail = activeEmail,
                        themeSettings = themeSettings,
                        onSelectPreset = { viewModel.selectThemePreset(it) },
                        onPickWallpaper = { uri -> viewModel.applyPickedWallpaper(uri) },
                        onPickAppIcon = { uri -> viewModel.applyPickedAppIcon(uri) },
                        onPreviewTheme = { transform -> viewModel.previewThemeSettings(transform) },
                        onUpdateTheme = { transform -> viewModel.commitThemeSettings(transform) },
                        onResetTheme = { viewModel.resetThemeToDefault() },
                        onDismiss = { showThemeDialog = false }
                    )
                }

                if (showNotificationsDialog) {
                    val scheduledCount = remember(activeBundle, notificationSettings.taskLeadMinutes) {
                        viewModel.getScheduledNotificationCount()
                    }
                    NotificationSettingsDialog(
                        settings = notificationSettings,
                        hasPermission = hasNotificationPermission,
                        scheduledTaskCount = scheduledCount,
                        onRequestPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onOpenSystemSettings = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                val fallback = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                runCatching { context.startActivity(fallback) }
                            }
                        },
                        onUpdateSettings = { transform -> viewModel.updateNotificationSettings(transform) },
                        onSendTestNotification = {
                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.sendTestNotificationNow()
                            }
                        },
                        onDismiss = { showNotificationsDialog = false }
                    )
                }

                pendingWallpaperPrompt?.let { pending ->
                    OptimizeWallpaperDialog(
                        pending = pending,
                        onKeepOriginal = { viewModel.resolveWallpaperPrompt(optimize = false) },
                        onOptimizeAndSave = { viewModel.resolveWallpaperPrompt(optimize = true) },
                        onDismiss = { viewModel.dismissWallpaperPrompt() }
                    )
                }

                if (showToolsDialog) {
                    ToolsBackupDialog(
                        selectedWeek = selectedWeek,
                        onExportIcsText = { viewModel.buildIcsText() },
                        onExportJsonText = { viewModel.buildJsonBackupText() },
                        onImportJsonText = { text -> viewModel.importJsonBackup(text) },
                        onShowMessage = { title, msg, isErr -> viewModel.postToast(title, msg, isError = isErr) },
                        onDismiss = { showToolsDialog = false }
                    )
                }

                if (showAccountDialog) {
                    AccountProfileDialog(
                        bundle = activeBundle,
                        activeEmail = activeEmail,
                        savedEmails = savedEmails,
                        onSwitchAccount = { email, carry, pass -> viewModel.requestSwitchAccount(email, carry, pass) },
                        onLogoutToGuest = { viewModel.logoutToGuest() },
                        onRemoveAccount = { email -> viewModel.removeSavedAccount(email) },
                        onEnableSecurity = { secret, lock -> viewModel.enableProfileSecurity(secret, lock) },
                        onUpdateLockOnLoad = { lock -> viewModel.updateLockOnLoad(lock) },
                        onVerifyCurrentSecret = { secret -> viewModel.verifyCurrentSecret(secret) },
                        onDisableSecurity = { viewModel.disableProfileSecurity() },
                        onBuildSyncPackage = { pin -> viewModel.buildTgbSyncText(pin) },
                        onImportSyncPackage = { raw, pin -> viewModel.importTgbSyncText(raw, pin) },
                        onShowMessage = { title, msg, isErr -> viewModel.postToast(title, msg, isError = isErr) },
                        onDismiss = { showAccountDialog = false }
                    )
                }

                if (showShortcutsDialog) {
                    ShortcutsDialog(
                        enabled = shortcutsEnabled,
                        bindings = shortcutBindings,
                        onToggleEnabled = { viewModel.setShortcutsEnabled(it) },
                        onUpdateBinding = { actionKey, key -> viewModel.updateShortcutBinding(actionKey, key) },
                        onResetShortcuts = { viewModel.resetShortcuts() },
                        onDismiss = { showShortcutsDialog = false }
                    )
                }

                startupLockEmail?.let { lockedEmail ->
                    SecurityPinDialog(
                        title = "Mở khóa hồ sơ",
                        subtitle = lockedEmail,
                        allowCancel = true,
                        cancelLabel = "Dùng Chế độ Khách",
                        onDismiss = { viewModel.fallbackStartupToGuest() },
                        onSubmit = { pin -> viewModel.unlockStartupProfile(pin) }
                    )
                }

                pendingAccountSwitch?.let { pending ->
                    SecurityPinDialog(
                        title = "Hồ sơ đang được bảo vệ",
                        subtitle = pending.email,
                        allowCancel = true,
                        cancelLabel = "Hủy",
                        onDismiss = { viewModel.dismissPendingAccountSwitch() },
                        onSubmit = { pin -> viewModel.verifyPendingAccountSwitch(pin) }
                    )
                }

            }

            if (showAssistantDialog && bundle != null) {
                val activeBundle = bundle!!
                val assistantMessages by assistantViewModel.messages.collectAsStateWithLifecycle()
                val assistantUiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
                val assistantMood by assistantViewModel.mood.collectAsStateWithLifecycle()
                val attachedImageUri by assistantViewModel.attachedImageUri.collectAsStateWithLifecycle()
                val scheduleContext = remember(activeBundle, profileMetrics, selectedWeek, selectedDay, nowHHMM) {
                    AssistantScheduleContext.build(
                        bundle = activeBundle,
                        metrics = profileMetrics,
                        selectedWeek = selectedWeek,
                        selectedDay = selectedDay,
                        nowHHMM = nowHHMM
                    )
                }
                AssistantDialog(
                    messages = assistantMessages,
                    uiState = assistantUiState,
                    mood = assistantMood,
                    attachedImageUri = attachedImageUri,
                    scheduleContext = scheduleContext,
                    onSendMessage = { text -> assistantViewModel.sendMessage(text, scheduleContext) },
                    onAttachImage = { uri -> assistantViewModel.setAttachedImage(uri) },
                    onClearImage = { assistantViewModel.clearAttachedImage() },
                    onTapCompanion = { assistantViewModel.onCompanionTapped() },
                    onStop = { assistantViewModel.stopGeneration() },
                    onRetry = { assistantViewModel.retryLast() },
                    onClearChat = { assistantViewModel.clearChat() },
                    onCopied = {
                        viewModel.postToast("Yattaaa! Thành công rồi!", "Đã sao chép câu trả lời của Aeon•Aha rồi nè~")
                    },
                    onDismiss = { showAssistantDialog = false }
                )
            }

            ToastBanner(
                toast = toast,
                onDismiss = { viewModel.dismissToast() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .widthIn(max = 520.dp)
            )

            ConfettiOverlay(triggerCount = confettiTrigger)
        }
    }
}

private fun keyToShortcutString(key: Key): String? = when (key) {
    Key.Spacebar -> " "
    Key.Slash -> "/"
    Key.A -> "a"; Key.B -> "b"; Key.C -> "c"; Key.D -> "d"; Key.E -> "e"
    Key.F -> "f"; Key.G -> "g"; Key.H -> "h"; Key.I -> "i"; Key.J -> "j"
    Key.K -> "k"; Key.L -> "l"; Key.M -> "m"; Key.N -> "n"; Key.O -> "o"
    Key.P -> "p"; Key.Q -> "q"; Key.R -> "r"; Key.S -> "s"; Key.T -> "t"
    Key.U -> "u"; Key.V -> "v"; Key.W -> "w"; Key.X -> "x"; Key.Y -> "y"
    Key.Z -> "z"
    Key.Zero -> "0"; Key.One -> "1"; Key.Two -> "2"; Key.Three -> "3"; Key.Four -> "4"
    Key.Five -> "5"; Key.Six -> "6"; Key.Seven -> "7"; Key.Eight -> "8"; Key.Nine -> "9"
    else -> null
}

@Composable
private fun TopAppHeader(
    activeEmail: String,
    clockFlow: StateFlow<String>,
    themeSettings: ThemeSettings,
    activeLayoutMode: AppLayoutMode,
    isCompactWidth: Boolean,
    notificationsActive: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSelectLayoutMode: (AppLayoutMode) -> Unit,
    onOpenAccount: () -> Unit,
    onQuickAddTask: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = if (isCompactWidth) 10.dp else 16.dp, vertical = 6.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 10.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.glassSubSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("open_drawer_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Mở bảng công cụ",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))
                            )
                        )
                        .clickable(onClick = onOpenTheme)
                        .testTag("header_icon_button")
                ) {
                    val useBundledIcon = themeSettings.useBundledAppIcon && themeSettings.appIconImagePath.isBlank()
                    EmojiOrImageIcon(
                        emoji = themeSettings.appIconEmoji,
                        customImagePath = themeSettings.appIconImagePath,
                        bundledDrawableRes = if (useBundledIcon) R.drawable.launcher_icon_art else null,
                        modifier = if (useBundledIcon || themeSettings.appIconImagePath.isNotBlank()) Modifier.fillMaxSize() else Modifier.size(32.dp),
                        fontSizeSp = 19
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Baymaxie Tracking",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isCompactWidth) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "● Đã lưu",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.successText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    HeaderClockText(clockFlow = clockFlow)
                }

                // Baymaxie AI Assistant Shortcut
                Surface(
                    onClick = onOpenAssistant,
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.accentSoftBg,
                    border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("header_assistant_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Mở trợ lý Aeon•Aha",
                            tint = tokens.accentText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Notification & Streak Reminder Shortcut
                Surface(
                    onClick = onOpenNotifications,
                    shape = RoundedCornerShape(10.dp),
                    color = if (notificationsActive) tokens.accentSoftBg else RoseAlert.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (notificationsActive) tokens.accentPrimary.copy(alpha = 0.25f) else RoseAlert.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .testTag("header_notifications_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (notificationsActive) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                            contentDescription = "Cài đặt thông báo & Streak",
                            tint = if (notificationsActive) tokens.accentText else tokens.dangerText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Dual PC / Mobile icon-only segmented switch matching #btnViewDesktop / #btnViewMobile
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(modifier = Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        LayoutModeIconChip(
                            icon = Icons.Default.Computer,
                            contentDescription = "Giao diện PC",
                            selected = activeLayoutMode == AppLayoutMode.DESKTOP,
                            onClick = { onSelectLayoutMode(AppLayoutMode.DESKTOP) },
                            modifier = Modifier.testTag("btn_view_desktop")
                        )
                        LayoutModeIconChip(
                            icon = Icons.Default.Smartphone,
                            contentDescription = "Giao diện Điện thoại",
                            selected = activeLayoutMode == AppLayoutMode.MOBILE,
                            onClick = { onSelectLayoutMode(AppLayoutMode.MOBILE) },
                            modifier = Modifier.testTag("btn_view_mobile")
                        )
                    }
                }

                // Account Button matching #btnAccount
                Surface(
                    onClick = onOpenAccount,
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.accentSoftBg,
                    border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("account_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = if (isCompactWidth) 8.dp else 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Tài khoản",
                            tint = tokens.accentText,
                            modifier = Modifier.size(18.dp)
                        )
                        if (!isCompactWidth || activeEmail.isNotBlank()) {
                            Text(
                                text = activeEmail.ifBlank { "Tài khoản" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = if (isCompactWidth) 64.dp else 108.dp)
                            )
                        }
                    }
                }

                if (activeLayoutMode == AppLayoutMode.DESKTOP) {
                    Surface(
                        onClick = onQuickAddTask,
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.accentPrimary,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_add_task_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = tokens.onAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isCompactWidth) "Thêm" else "Thêm công việc",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.onAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderClockText(clockFlow: StateFlow<String>) {
    val clockText by clockFlow.collectAsStateWithLifecycle()
    Text(
        text = clockText,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MiniFloatingControlBarHost(
    focusFlow: StateFlow<FocusTimerState>,
    ambientPlaying: Boolean,
    onOpenFocus: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleAmbient: () -> Unit,
    onOpenSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusState by focusFlow.collectAsStateWithLifecycle()
    MiniFloatingControlBar(
        focusState = focusState,
        ambientPlaying = ambientPlaying,
        onOpenFocus = onOpenFocus,
        onToggleFocus = onToggleFocus,
        onToggleAmbient = onToggleAmbient,
        onOpenSound = onOpenSound,
        modifier = modifier
    )
}

@Composable
private fun LayoutModeIconChip(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppThemeTokens.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "layout_chip_bg"
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "layout_chip_icon"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        shadowElevation = 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MobileBottomNavBar(
    currentTab: MainTab,
    ambientPlaying: Boolean,
    focusRunning: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenSound: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Surface(
        color = tokens.glassSurface.copy(alpha = 0.96f),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MobileNavItem(
                icon = Icons.Default.CalendarMonth,
                label = "Lịch trình",
                selected = currentTab == MainTab.SCHEDULE || currentTab == MainTab.WORKFLOW,
                activeColor = tokens.accentText,
                activeBg = tokens.accentSoftBg,
                onClick = { onSelectTab(MainTab.SCHEDULE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_schedule")
            )
            MobileNavItem(
                icon = Icons.Default.BarChart,
                label = "Tiến độ",
                selected = currentTab == MainTab.PROGRESS,
                activeColor = tokens.accentText,
                activeBg = tokens.accentSoftBg,
                onClick = { onSelectTab(MainTab.PROGRESS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_progress")
            )
            MobileNavItem(
                icon = Icons.Default.CardGiftcard,
                label = "Thưởng",
                selected = currentTab == MainTab.REWARDS,
                activeColor = tokens.accentText,
                activeBg = tokens.accentSoftBg,
                onClick = { onSelectTab(MainTab.REWARDS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_rewards")
            )
            MobileNavItem(
                icon = Icons.Default.Timer,
                label = "Tập trung",
                selected = focusRunning,
                activeColor = tokens.dangerText,
                activeBg = RoseAlert.copy(alpha = 0.12f),
                onClick = onOpenFocus,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_focus")
            )
            MobileNavItem(
                icon = Icons.Default.Headphones,
                label = "Nhạc nền",
                selected = ambientPlaying,
                activeColor = tokens.bonusText,
                activeBg = VioletBonus.copy(alpha = 0.12f),
                onClick = onOpenSound,
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_sound")
            )
        }
    }
}

@Composable
private fun MobileNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeBg else Color.Transparent,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LeftToolDrawer(
    themeSettings: ThemeSettings,
    currentTab: MainTab,
    activeLayoutMode: AppLayoutMode,
    ambientPlaying: Boolean,
    onClose: () -> Unit,
    onSetLayoutMode: (AppLayoutMode) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenShortcuts: () -> Unit,
    onOpenResetWeek: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            // Drawer Header matching #leftToolDrawer header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))))
                ) {
                    Text("⚡", fontSize = 18.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Thanh Công Cụ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "Vuốt trái để đóng",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_drawer_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Đóng thanh công cụ")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Switcher box: CHẾ ĐỘ GIAO DIỆN
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CHẾ ĐỘ GIAO DIỆN",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { onSetLayoutMode(AppLayoutMode.DESKTOP) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (activeLayoutMode == AppLayoutMode.DESKTOP) tokens.accentPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (activeLayoutMode == AppLayoutMode.DESKTOP) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_view_desktop")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Default.Computer,
                                    contentDescription = "Giao diện PC",
                                    tint = if (activeLayoutMode == AppLayoutMode.DESKTOP) tokens.onAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { onSetLayoutMode(AppLayoutMode.MOBILE) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (activeLayoutMode == AppLayoutMode.MOBILE) tokens.accentPrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (activeLayoutMode == AppLayoutMode.MOBILE) tokens.accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_view_mobile")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Default.Smartphone,
                                    contentDescription = "Giao diện Điện thoại",
                                    tint = if (activeLayoutMode == AppLayoutMode.MOBILE) tokens.onAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            Spacer(Modifier.height(10.dp))

            DrawerSectionLabel("KHÔNG GIAN CHÍNH")
            DrawerNavItem(
                icon = Icons.Default.CalendarMonth,
                label = "Lịch trình tuần",
                selected = currentTab == MainTab.SCHEDULE,
                tint = tokens.accentText,
                modifier = Modifier.testTag("drawer_nav_schedule")
            ) { onNavigateTab(MainTab.SCHEDULE) }

            DrawerNavItem(
                icon = Icons.Default.BarChart,
                label = "Tiến độ & Biểu đồ",
                selected = currentTab == MainTab.PROGRESS,
                tint = tokens.accentText,
                modifier = Modifier.testTag("drawer_nav_progress")
            ) { onNavigateTab(MainTab.PROGRESS) }

            DrawerNavItem(
                icon = Icons.Default.CardGiftcard,
                label = "Phần thưởng & Cột mốc",
                selected = currentTab == MainTab.REWARDS,
                tint = tokens.warningText,
                modifier = Modifier.testTag("drawer_nav_rewards")
            ) { onNavigateTab(MainTab.REWARDS) }

            DrawerNavItem(
                icon = Icons.AutoMirrored.Filled.ListAlt,
                label = "Quy trình công việc",
                selected = currentTab == MainTab.WORKFLOW,
                tint = tokens.infoText,
                modifier = Modifier.testTag("drawer_nav_workflow")
            ) { onNavigateTab(MainTab.WORKFLOW) }

            Spacer(Modifier.height(10.dp))
            DrawerSectionLabel("TIỆN ÍCH & THƯ GIÃN")

            DrawerNavItem(
                icon = Icons.Default.AutoAwesome,
                label = "Trợ lý Aeon•Aha",
                selected = false,
                tint = tokens.accentText,
                modifier = Modifier.testTag("drawer_assistant_button")
            ) { onOpenAssistant() }

            DrawerNavItem(
                icon = Icons.Default.Timer,
                label = "Chế độ Tập trung",
                selected = false,
                tint = tokens.dangerText
            ) { onOpenFocus() }

            Surface(
                onClick = onOpenSound,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Headphones, contentDescription = null, tint = tokens.bonusText, modifier = Modifier.size(19.dp))
                    Text(
                        text = "Nhạc & Âm thanh",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (ambientPlaying) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(EmeraldSuccess)
                        )
                    }
                }
            }

            DrawerNavItem(
                icon = Icons.Default.AutoAwesome,
                label = "Lịch sử Wrapped",
                selected = false,
                tint = tokens.warningText
            ) { onOpenWrapped() }

            Spacer(Modifier.height(10.dp))
            DrawerSectionLabel("TÙY CHỈNH & HỆ THỐNG")

            DrawerNavItem(
                icon = Icons.Default.Notifications,
                label = "Nhắc nhở & Streak",
                selected = false,
                tint = tokens.warningText,
                modifier = Modifier.testTag("drawer_notifications_button")
            ) { onOpenNotifications() }

            DrawerNavItem(
                icon = Icons.Default.Palette,
                label = "Giao diện",
                selected = false,
                tint = tokens.accentText
            ) { onOpenTheme() }

            Surface(
                onClick = onOpenTheme,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    EmojiOrImageIcon(
                        emoji = themeSettings.appIconEmoji,
                        customImagePath = themeSettings.appIconImagePath,
                        bundledDrawableRes = if (themeSettings.useBundledAppIcon) R.drawable.launcher_icon_art else null,
                        modifier = Modifier.size(20.dp),
                        fontSizeSp = 15
                    )
                    Text(
                        text = "Đổi biểu tượng app",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            DrawerNavItem(
                icon = Icons.Default.Download,
                label = "Lịch & Sao lưu",
                selected = false,
                tint = tokens.successText
            ) { onOpenTools() }

            DrawerNavItem(
                icon = Icons.Default.Keyboard,
                label = "Tùy chỉnh phím tắt",
                selected = false,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("drawer_shortcuts_button")
            ) { onOpenShortcuts() }

            DrawerNavItem(
                icon = Icons.Default.Refresh,
                label = "Đặt lại tuần này",
                selected = false,
                tint = tokens.dangerText
            ) { onOpenResetWeek() }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalAppThemeTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) tokens.accentSoftBg else Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) tokens.accentText else tint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.accentText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
