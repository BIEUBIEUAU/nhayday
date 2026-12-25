package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppRepository
import com.example.ui.ActiveSessionPhase
import com.example.ui.MainViewModel
import com.example.ui.components.FireworksOverlay
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RestScreen
import com.example.ui.screens.SessionCompleteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.AnhKhoiTheme
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenPrimary
import kotlinx.coroutines.delay

private object Routes {
    const val HOME = "home"
    const val COLLECTION = "collection"
    const val STATS = "stats"
    const val SETTINGS = "settings"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnhKhoiTheme {
                AnhKhoiApp(
                    viewModel = viewModel,
                    onKeepScreenOn = { keep ->
                        if (keep) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AnhKhoiApp(
    viewModel: MainViewModel,
    onKeepScreenOn: (Boolean) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val growthRecords by viewModel.growthRecords.collectAsStateWithLifecycle()
    val unlockedIds by viewModel.unlockedItemIds.collectAsStateWithLifecycle()
    val savedVideos by viewModel.savedVideos.collectAsStateWithLifecycle()
    val selectedTarget by viewModel.selectedTargetJumps.collectAsStateWithLifecycle()
    val selectedSets by viewModel.selectedSetsCount.collectAsStateWithLifecycle()
    val workoutState by viewModel.workoutState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val celebrationMessage by viewModel.celebrationMessage.collectAsStateWithLifecycle()

    val stats = remember(workouts) { AppRepository.computeStats(workouts) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(celebrationMessage) {
        if (celebrationMessage != null) {
            delay(2500L)
            viewModel.clearCelebration()
        }
    }

    // Keep screen awake during active jump & rest screens
    val isWorkoutActive = workoutState.phase != ActiveSessionPhase.IDLE
    DisposableEffect(isWorkoutActive) {
        onKeepScreenOn(isWorkoutActive)
        onDispose { onKeepScreenOn(false) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (workoutState.phase) {
            ActiveSessionPhase.JUMPING -> {
                WorkoutScreen(
                    state = workoutState,
                    settings = settings,
                    videoRecorder = viewModel.videoRecorder,
                    onAiJump = viewModel::onAiJumpDetected,
                    onTrackingUpdate = viewModel::onTrackingUpdate,
                    onAdjustJumps = viewModel::adjustJumpsManually,
                    onTogglePause = viewModel::togglePause,
                    onStartRecording = viewModel::startRecordingVideo,
                    onStopRecording = viewModel::stopRecordingVideoManually,
                    onVideoError = viewModel::setVideoError,
                    onOpenFatigueDialog = viewModel::openFatigueDialog,
                    onFinishWorkout = { viewModel.finishWorkoutSession(completedAll = false) }
                )
            }

            ActiveSessionPhase.RESTING -> {
                RestScreen(
                    state = workoutState,
                    musicEnabled = settings.bgMusicEnabled,
                    onSkipRest = viewModel::skipRestAndContinue,
                    onEndSession = { viewModel.finishWorkoutSession(completedAll = false) }
                )
            }

            ActiveSessionPhase.COMPLETE -> {
                SessionCompleteScreen(
                    state = workoutState,
                    onConfirmSaveVideo = viewModel::confirmSaveVideo,
                    onDeclineSaveVideo = viewModel::declineSaveVideo,
                    onReturnHome = viewModel::dismissCompleteSession
                )
            }

            ActiveSessionPhase.IDLE -> {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

                val tabs = remember {
                    listOf(
                        BottomTab(Routes.HOME, "Trang chủ", Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
                        BottomTab(Routes.COLLECTION, "Bộ sưu tập", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard, "tab_collection"),
                        BottomTab(Routes.STATS, "Thống kê", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "tab_stats"),
                        BottomTab(Routes.SETTINGS, "Cài đặt", Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
                    )
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = GreenPrimary,
                                        selectedTextColor = GreenPrimary,
                                        indicatorColor = GreenContainer
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                settings = settings,
                                stats = stats,
                                selectedTarget = selectedTarget,
                                selectedSets = selectedSets,
                                onSelectTarget = viewModel::selectTarget,
                                onSelectSets = viewModel::selectSets,
                                onStartWorkout = viewModel::startWorkoutSession
                            )
                        }
                        composable(Routes.COLLECTION) {
                            CollectionScreen(
                                settings = settings,
                                stats = stats,
                                unlockedIds = unlockedIds,
                                onUnlockOrEquip = viewModel::unlockOrEquipItem,
                                onClaimMission = viewModel::claimMission,
                                onClaimWeeklyBonus = viewModel::claimWeeklyBonus
                            )
                        }
                        composable(Routes.STATS) {
                            StatsScreen(
                                stats = stats,
                                workouts = workouts,
                                growthRecords = growthRecords,
                                onAddGrowthRecord = viewModel::addGrowthRecord,
                                onDeleteGrowthRecord = viewModel::deleteGrowthRecord
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                savedVideos = savedVideos,
                                videoRecorder = viewModel.videoRecorder,
                                onUpdateSettings = viewModel::updateSettings,
                                onTestVoice = {
                                    viewModel.soundEngine.speak("Bắt đầu tập luyện! Cố lên nhà vô địch!", flushQueue = true)
                                },
                                onDeleteVideo = viewModel::deleteSavedVideo,
                                onShowMessage = viewModel::showSnackbar
                            )
                        }
                    }
                }
            }
        }

        // Global fireworks for unlocked rewards/missions
        FireworksOverlay(
            visible = celebrationMessage != null,
            bannerText = celebrationMessage,
            modifier = Modifier.fillMaxSize()
        )
    }
}
