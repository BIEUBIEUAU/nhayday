package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.CollectibleItem
import com.example.data.GamificationCatalog
import com.example.data.MissionDef
import com.example.data.WorkoutStatsSummary
import com.example.data.local.AppDatabase
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.SavedVideoEntity
import com.example.data.local.SettingsStore
import com.example.data.local.UserSettings
import com.example.data.local.VideoRecordMode
import com.example.data.local.WorkoutSessionEntity
import com.example.engine.NormalizedSkeleton
import com.example.engine.SoundAndVoiceEngine
import com.example.engine.TrackingStatus
import com.example.engine.VideoRecorderManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ActiveSessionPhase {
    IDLE,
    JUMPING,
    RESTING,
    COMPLETE
}

data class ActiveWorkoutState(
    val phase: ActiveSessionPhase = ActiveSessionPhase.IDLE,
    val targetPerSet: Int = 200,
    val totalSetsPlanned: Int = 3,
    val currentSetIndex: Int = 1,
    val currentSetJumps: Int = 0,
    val setsCompleted: Int = 0,
    val totalSessionJumps: Int = 0,
    val bestSetJumpsInSession: Int = 0,
    val sessionCoinsEarned: Int = 0,
    val elapsedWorkoutSeconds: Int = 0,
    val restTotalSeconds: Int = 300,
    val restRemainingSeconds: Int = 300,
    val isPaused: Boolean = false,
    val trackingStatus: TrackingStatus = TrackingStatus.READY,
    val cadencePerMinute: Int = 0,
    val fullBodyVisible: Boolean = false,
    val skeleton: NormalizedSkeleton? = null,
    val isRecordingVideo: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val videoRecordingError: String? = null,
    val showSaveVideoDialog: Boolean = false,
    val showMilestoneFireworks: Boolean = false,
    val milestoneBannerText: String? = null,
    val showSafetyFatigueDialog: Boolean = false,
    val lastSetRecordedJumps: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    val repository = AppRepository(db.appDao(), settingsStore)
    val soundEngine = SoundAndVoiceEngine(application)
    val videoRecorder = VideoRecorderManager(application)

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val workouts: StateFlow<List<WorkoutSessionEntity>> = repository.workouts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val growthRecords: StateFlow<List<GrowthRecordEntity>> = repository.growthRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unlockedItemIds: StateFlow<Set<String>> = repository.unlockedItemIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, GamificationCatalog.defaultUnlockedIds)

    val savedVideos: StateFlow<List<SavedVideoEntity>> = repository.savedVideos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedTargetJumps = MutableStateFlow(200)
    val selectedTargetJumps: StateFlow<Int> = _selectedTargetJumps.asStateFlow()

    private val _selectedSetsCount = MutableStateFlow(3)
    val selectedSetsCount: StateFlow<Int> = _selectedSetsCount.asStateFlow()

    private val _workoutState = MutableStateFlow(ActiveWorkoutState())
    val workoutState: StateFlow<ActiveWorkoutState> = _workoutState.asStateFlow()

    private val _celebrationMessage = MutableStateFlow<String?>(null)
    val celebrationMessage: StateFlow<String?> = _celebrationMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null
    private var restJob: Job? = null
    private var fireworksJob: Job? = null
    private var hasSpokenNearGoal = false
    private var hasSpokenPrepareNext = false
    private var lastMilestoneAt = 0
    private var sessionSaved = false
    private var initializedDefaults = false

    init {
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.updatePreferences(
                    musicEnabled = s.bgMusicEnabled,
                    sfxEnabled = s.sfxEnabled,
                    voiceEnabled = s.voiceEnabled,
                    masterVolume = s.masterVolume
                )
                if (!initializedDefaults && s.defaultTargetJumps > 0) {
                    initializedDefaults = true
                    _selectedTargetJumps.value = s.defaultTargetJumps
                    _selectedSetsCount.value = s.defaultSetsCount
                }
            }
        }
    }

    fun selectTarget(jumps: Int) {
        _selectedTargetJumps.value = jumps.coerceIn(20, 2000)
    }

    fun selectSets(sets: Int) {
        _selectedSetsCount.value = sets.coerceIn(1, 10)
    }

    fun getCurrentStats(): WorkoutStatsSummary = AppRepository.computeStats(workouts.value)

    fun startWorkoutSession() {
        val currentSettings = settings.value
        val target = _selectedTargetJumps.value
        val sets = _selectedSetsCount.value
        hasSpokenNearGoal = false
        hasSpokenPrepareNext = false
        lastMilestoneAt = 0
        sessionSaved = false

        _workoutState.value = ActiveWorkoutState(
            phase = ActiveSessionPhase.JUMPING,
            targetPerSet = target,
            totalSetsPlanned = sets,
            currentSetIndex = 1,
            currentSetJumps = 0,
            setsCompleted = 0,
            totalSessionJumps = 0,
            bestSetJumpsInSession = 0,
            sessionCoinsEarned = 0,
            elapsedWorkoutSeconds = 0,
            restTotalSeconds = currentSettings.defaultRestSeconds,
            restRemainingSeconds = currentSettings.defaultRestSeconds,
            isPaused = false,
            trackingStatus = TrackingStatus.READY
        )

        soundEngine.stopRestMusic()
        soundEngine.playStartWhistle()
        soundEngine.speak("Bắt đầu tập luyện!", flushQueue = true)
        startElapsedTimer()
    }

    private fun startElapsedTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val ws = _workoutState.value
                if (ws.phase == ActiveSessionPhase.JUMPING && !ws.isPaused) {
                    _workoutState.update { it.copy(elapsedWorkoutSeconds = it.elapsedWorkoutSeconds + 1) }
                }
            }
        }
    }

    fun onAiJumpDetected() {
        val ws = _workoutState.value
        if (ws.phase != ActiveSessionPhase.JUMPING || ws.isPaused) return
        incrementJumpBy(1)
    }

    fun onTrackingUpdate(
        status: TrackingStatus,
        cadence: Int,
        fullBodyVisible: Boolean,
        skeleton: NormalizedSkeleton?
    ) {
        val ws = _workoutState.value
        if (ws.phase != ActiveSessionPhase.JUMPING) return
        _workoutState.update {
            it.copy(
                trackingStatus = if (it.isPaused) TrackingStatus.PAUSED else status,
                cadencePerMinute = if (it.isPaused) 0 else cadence,
                fullBodyVisible = fullBodyVisible,
                skeleton = skeleton
            )
        }
    }

    fun adjustJumpsManually(delta: Int) {
        val ws = _workoutState.value
        if (ws.phase != ActiveSessionPhase.JUMPING) return
        if (delta > 0) {
            incrementJumpBy(delta)
        } else if (delta < 0 && ws.currentSetJumps > 0) {
            val newSet = (ws.currentSetJumps + delta).coerceAtLeast(0)
            val diff = ws.currentSetJumps - newSet
            _workoutState.update {
                it.copy(
                    currentSetJumps = newSet,
                    totalSessionJumps = (it.totalSessionJumps - diff).coerceAtLeast(0)
                )
            }
        }
    }

    private fun incrementJumpBy(delta: Int) {
        val ws = _workoutState.value
        val newSetJumps = ws.currentSetJumps + delta
        val newTotalJumps = ws.totalSessionJumps + delta
        val newBest = maxOf(ws.bestSetJumpsInSession, newSetJumps)

        _workoutState.update {
            it.copy(
                currentSetJumps = newSetJumps,
                totalSessionJumps = newTotalJumps,
                bestSetJumpsInSession = newBest
            )
        }

        // Milestone chimes every 50 jumps
        if (newSetJumps < ws.targetPerSet && newSetJumps / 50 > lastMilestoneAt / 50) {
            lastMilestoneAt = newSetJumps
            soundEngine.playMilestoneChime()
            soundEngine.speak("Tuyệt vời!", flushQueue = false)
            triggerFireworks("Tuyệt vời! $newSetJumps cái!")
        }

        // Encourage near goal (80%)
        val nearThreshold = (ws.targetPerSet * 0.8f).toInt()
        if (!hasSpokenNearGoal && newSetJumps >= nearThreshold && newSetJumps < ws.targetPerSet) {
            hasSpokenNearGoal = true
            soundEngine.speak("Cố lên, bạn sắp hoàn thành rồi!", flushQueue = false)
        }

        // Set completed!
        if (newSetJumps >= ws.targetPerSet) {
            completeCurrentSet(newSetJumps)
        }
    }

    private fun completeCurrentSet(finalSetJumps: Int) {
        val ws = _workoutState.value
        val setCoins = GamificationCatalog.coinsForSet(ws.targetPerSet)
        val completedCount = ws.setsCompleted + 1
        val allSetsDone = completedCount >= ws.totalSetsPlanned

        soundEngine.playSetCompleteFanfare()
        triggerFireworks("Hoàn thành lượt $completedCount!")

        if (allSetsDone) {
            val bonusCoins = ws.sessionCoinsEarned + setCoins + GamificationCatalog.SESSION_BONUS_COINS
            _workoutState.update {
                it.copy(
                    setsCompleted = completedCount,
                    sessionCoinsEarned = bonusCoins,
                    lastSetRecordedJumps = finalSetJumps
                )
            }
            finishWorkoutSession(completedAll = true)
        } else {
            _workoutState.update {
                it.copy(
                    phase = ActiveSessionPhase.RESTING,
                    setsCompleted = completedCount,
                    sessionCoinsEarned = it.sessionCoinsEarned + setCoins,
                    lastSetRecordedJumps = finalSetJumps,
                    restRemainingSeconds = it.restTotalSeconds,
                    isPaused = false,
                    skeleton = null
                )
            }
            soundEngine.speak("Đã hoàn thành lượt tập! Đến giờ nghỉ ngơi!", flushQueue = true)
            // Pause video recording during rest if mode is JUMP_ONLY
            if (settings.value.videoRecordMode == VideoRecordMode.JUMP_ONLY && ws.isRecordingVideo) {
                videoRecorder.pauseRecording()
                _workoutState.update { it.copy(isRecordingPaused = true) }
            }
            startRestCountdown()
        }
    }

    private fun startRestCountdown() {
        restJob?.cancel()
        hasSpokenPrepareNext = false
        soundEngine.setDucking(false)
        soundEngine.playRestMusic()

        restJob = viewModelScope.launch {
            val startRealtime = SystemClock.elapsedRealtime()
            val totalSeconds = _workoutState.value.restTotalSeconds
            var lastTickShown = totalSeconds

            while (isActive && _workoutState.value.phase == ActiveSessionPhase.RESTING) {
                val elapsedSec = ((SystemClock.elapsedRealtime() - startRealtime) / 1000L).toInt()
                val remaining = (totalSeconds - elapsedSec).coerceAtLeast(0)

                if (remaining != lastTickShown) {
                    lastTickShown = remaining
                    _workoutState.update { it.copy(restRemainingSeconds = remaining) }

                    // Final 10 seconds special sequence!
                    if (remaining in 1..10) {
                        soundEngine.setDucking(true)
                        if (remaining == 4 && !hasSpokenPrepareNext) {
                            hasSpokenPrepareNext = true
                            soundEngine.speak("Chuẩn bị nhảy lượt tiếp theo!", flushQueue = true)
                        } else {
                            soundEngine.playCountdownBeep(isFinalGo = false)
                        }
                    }

                    if (remaining == 0) {
                        soundEngine.playCountdownBeep(isFinalGo = true)
                        beginNextSetFromRest()
                        break
                    }
                }
                delay(150L)
            }
        }
    }

    fun skipRestAndContinue() {
        if (_workoutState.value.phase != ActiveSessionPhase.RESTING) return
        beginNextSetFromRest()
    }

    private fun beginNextSetFromRest() {
        restJob?.cancel()
        soundEngine.stopRestMusic()
        hasSpokenNearGoal = false
        hasSpokenPrepareNext = false
        lastMilestoneAt = 0

        _workoutState.update {
            it.copy(
                phase = ActiveSessionPhase.JUMPING,
                currentSetIndex = it.setsCompleted + 1,
                currentSetJumps = 0,
                restRemainingSeconds = it.restTotalSeconds,
                isPaused = false,
                trackingStatus = TrackingStatus.READY
            )
        }

        if (settings.value.videoRecordMode == VideoRecordMode.JUMP_ONLY &&
            _workoutState.value.isRecordingVideo
        ) {
            videoRecorder.resumeRecording()
            _workoutState.update { it.copy(isRecordingPaused = false) }
        }

        soundEngine.playStartWhistle()
        soundEngine.speak("Bắt đầu lượt tiếp theo!", flushQueue = true)
    }

    fun togglePause() {
        val nextPaused = !_workoutState.value.isPaused
        _workoutState.update {
            it.copy(
                isPaused = nextPaused,
                trackingStatus = if (nextPaused) TrackingStatus.PAUSED else TrackingStatus.READY
            )
        }
        if (nextPaused && _workoutState.value.isRecordingVideo &&
            settings.value.videoRecordMode == VideoRecordMode.JUMP_ONLY
        ) {
            videoRecorder.pauseRecording()
            _workoutState.update { it.copy(isRecordingPaused = true) }
        } else if (!nextPaused && _workoutState.value.isRecordingVideo) {
            videoRecorder.resumeRecording()
            _workoutState.update { it.copy(isRecordingPaused = false) }
        }
    }

    fun openFatigueDialog(show: Boolean) {
        _workoutState.update { it.copy(showSafetyFatigueDialog = show) }
    }

    fun startRecordingVideo(audioGranted: Boolean) {
        videoRecorder.startRecording(
            audioGranted = audioGranted,
            onStarted = {
                _workoutState.update {
                    it.copy(
                        isRecordingVideo = true,
                        isRecordingPaused = false,
                        videoRecordingError = null
                    )
                }
                if (!audioGranted) {
                    showSnackbar("Đang quay video không âm thanh (chưa cấp quyền micro).")
                }
            },
            onError = { msg ->
                _workoutState.update {
                    it.copy(
                        isRecordingVideo = false,
                        isRecordingPaused = false,
                        videoRecordingError = msg
                    )
                }
                showSnackbar(msg)
            }
        )
    }

    fun stopRecordingVideoManually() {
        videoRecorder.stopRecording()
        _workoutState.update { it.copy(isRecordingVideo = false, isRecordingPaused = false) }
        showSnackbar("Đã dừng ghi video. Bạn sẽ chọn lưu hoặc xóa khi kết thúc buổi tập.")
    }

    fun setVideoError(msg: String) {
        _workoutState.update { it.copy(videoRecordingError = msg) }
        showSnackbar(msg)
    }

    fun finishWorkoutSession(completedAll: Boolean = false) {
        timerJob?.cancel()
        restJob?.cancel()
        soundEngine.stopRestMusic()

        val ws = _workoutState.value
        val hadRecording = ws.isRecordingVideo || videoRecorder.hasPendingTempVideo
        if (ws.isRecordingVideo) {
            videoRecorder.stopRecording()
        }

        val finalCoins = if (completedAll) {
            ws.sessionCoinsEarned
        } else {
            val partial = (ws.totalSessionJumps / 20).coerceAtLeast(if (ws.totalSessionJumps > 0) 5 else 0)
            ws.sessionCoinsEarned + partial
        }

        _workoutState.update {
            it.copy(
                phase = ActiveSessionPhase.COMPLETE,
                isRecordingVideo = false,
                isRecordingPaused = false,
                sessionCoinsEarned = finalCoins,
                showSaveVideoDialog = hadRecording,
                showSafetyFatigueDialog = false
            )
        }

        if (completedAll || ws.setsCompleted > 0) {
            soundEngine.speak("Chúc mừng nhà vô địch!", flushQueue = true)
            triggerFireworks("Chúc mừng nhà vô địch!")
        }

        if (!sessionSaved && ws.totalSessionJumps > 0) {
            sessionSaved = true
            viewModelScope.launch {
                repository.saveWorkout(
                    targetPerSet = ws.targetPerSet,
                    setsCompleted = ws.setsCompleted.coerceAtLeast(if (completedAll) ws.totalSetsPlanned else 0),
                    totalSetsPlanned = ws.totalSetsPlanned,
                    totalJumps = ws.totalSessionJumps,
                    durationSeconds = ws.elapsedWorkoutSeconds.coerceAtLeast(1),
                    coinsEarned = finalCoins,
                    bestSetJumps = ws.bestSetJumpsInSession
                )
            }
        }
    }

    fun confirmSaveVideo() {
        val ws = _workoutState.value
        _workoutState.update { it.copy(showSaveVideoDialog = false) }
        viewModelScope.launch {
            val result = videoRecorder.saveTempVideoToGallery(ws.totalSessionJumps)
            result.onSuccess { saved ->
                repository.saveVideoRecord(
                    SavedVideoEntity(
                        title = saved.title,
                        uriString = saved.uriString,
                        durationSeconds = ws.elapsedWorkoutSeconds.coerceAtLeast(1),
                        totalJumps = ws.totalSessionJumps,
                        createdAt = System.currentTimeMillis(),
                        isMediaStore = saved.isMediaStore
                    )
                )
                showSnackbar("Đã lưu video vào thư viện máy!")
            }.onFailure { err ->
                showSnackbar(err.localizedMessage ?: "Không thể lưu video.")
            }
        }
    }

    fun declineSaveVideo() {
        videoRecorder.discardTempVideo()
        _workoutState.update { it.copy(showSaveVideoDialog = false) }
        showSnackbar("Đã xóa video tạm an toàn.")
    }

    fun dismissCompleteSession() {
        if (videoRecorder.hasPendingTempVideo) {
            videoRecorder.discardTempVideo()
        }
        _workoutState.value = ActiveWorkoutState(phase = ActiveSessionPhase.IDLE)
    }

    fun triggerFireworks(bannerText: String) {
        fireworksJob?.cancel()
        _workoutState.update { it.copy(showMilestoneFireworks = true, milestoneBannerText = bannerText) }
        fireworksJob = viewModelScope.launch {
            delay(2200L)
            _workoutState.update { it.copy(showMilestoneFireworks = false, milestoneBannerText = null) }
        }
    }

    fun unlockOrEquipItem(item: CollectibleItem) {
        val unlocked = unlockedItemIds.value
        viewModelScope.launch {
            if (item.id in unlocked) {
                repository.equipItem(item)
                showSnackbar("Đã chọn ${item.name}!")
            } else {
                val success = repository.unlockAndEquip(item)
                if (success) {
                    soundEngine.playSetCompleteFanfare()
                    _celebrationMessage.value = "Chúc mừng! Bạn đã mở khóa ${item.name}!"
                } else {
                    showSnackbar("Chưa đủ xu! Cùng nhảy dây để kiếm thêm xu nhé.")
                }
            }
        }
    }

    fun claimMission(mission: MissionDef) {
        viewModelScope.launch {
            repository.claimMission(mission)
            soundEngine.playMilestoneChime()
            _celebrationMessage.value = "Nhận thưởng +${mission.rewardCoins} xu từ nhiệm vụ!"
        }
    }

    fun claimWeeklyBonus() {
        val stats = getCurrentStats()
        viewModelScope.launch {
            if (repository.claimWeeklyBonusIfEligible(stats)) {
                soundEngine.playSetCompleteFanfare()
                _celebrationMessage.value = "Thưởng mục tiêu tuần: +${GamificationCatalog.WEEKLY_GOAL_BONUS_COINS} xu!"
            }
        }
    }

    fun addGrowthRecord(heightCm: Float, weightKg: Float, note: String) {
        viewModelScope.launch {
            repository.addGrowthRecord(heightCm, weightKg, note)
            showSnackbar("Đã lưu chỉ số chiều cao và cân nặng!")
        }
    }

    fun deleteGrowthRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteGrowthRecord(id)
        }
    }

    fun deleteSavedVideo(video: SavedVideoEntity) {
        viewModelScope.launch {
            videoRecorder.deleteSavedVideoFile(video.uriString, video.isMediaStore)
            repository.deleteVideoRecord(video.id)
            showSnackbar("Đã xóa video.")
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun showSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearCelebration() {
        _celebrationMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        restJob?.cancel()
        soundEngine.release()
    }
}
