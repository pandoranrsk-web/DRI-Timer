package com.dritimer.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dritimer.app.DriTimerApp
import com.dritimer.app.R
import com.dritimer.app.data.PreferencesManager
import com.dritimer.app.data.PresetRepository
import com.dritimer.app.data.SavedPreset
import com.dritimer.app.engine.TimerEngine
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode
import com.dritimer.app.model.TimerConfig
import com.dritimer.app.model.TimerSnapshot
import com.dritimer.app.model.TimerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TimerViewModel(
    application: Application,
    private val prefs: PreferencesManager,
    private val repo: PresetRepository,
    private val engine: TimerEngine
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        (application as? DriTimerApp)?.preferencesManager
            ?: PreferencesManager(application),
        (application as? DriTimerApp)?.presetRepository
            ?: PresetRepository(com.dritimer.app.data.AppDatabase.getInstance(application).savedPresetDao()),
        (application as? DriTimerApp)?.timerEngine
            ?: TimerEngine(application)
    )

    private fun getString(resId: Int): String = getApplication<Application>().getString(resId)
    private fun getString(resId: Int, vararg formatArgs: Any): String = getApplication<Application>().getString(resId, *formatArgs)

    private val presetSaveInteractor = PresetSaveInteractor(repo)

    val timerSnapshot: StateFlow<TimerSnapshot> = engine.snapshot

    val timerState: StateFlow<TimerState> = engine.snapshot
        .map { it.state }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, engine.snapshot.value.state)

    val isFinishing: StateFlow<Boolean> = engine.snapshot
        .map { it.isFinishing }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val savedPresets: StateFlow<List<SavedPreset>> = repo.allPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(
        TimerUiState(
            minutesInput = prefs.lastTotalMinutes.toString(),
            secondsInput = "%02d".format(prefs.lastTotalSeconds),
            intervalInput = prefs.lastIntervalSeconds.toString(),
            intervalsEnabled = prefs.intervalsEnabled,
            signalMode = prefs.lastSignalMode,
            endMode = prefs.lastEndMode,
            themePreference = prefs.themeMode,
            showBatteryPrompt = !prefs.isBatteryDialogDismissed
        )
    )
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    init {
        syncConfigToEngine()
    }

    private var persistDebounceJob: Job? = null

    private fun persistCurrentConfigIfValid(immediate: Boolean = false) {
        val state = _uiState.value
        if (state.totalDurationSeconds > 0 && (!state.intervalsEnabled || state.intervalDurationSeconds > 0)) {
            persistDebounceJob?.cancel()
            if (immediate) {
                persistDebounceJob = null
                prefs.saveTimerConfig(
                    totalMinutes = state.totalMinutes,
                    totalSeconds = state.totalSeconds,
                    intervalSeconds = state.intervalDurationSeconds,
                    signalMode = state.signalMode,
                    endMode = state.endMode
                )
            } else {
                persistDebounceJob = viewModelScope.launch {
                    delay(400L)
                    val latest = _uiState.value
                    if (latest.totalDurationSeconds > 0 && (!latest.intervalsEnabled || latest.intervalDurationSeconds > 0)) {
                        prefs.saveTimerConfig(
                            totalMinutes = latest.totalMinutes,
                            totalSeconds = latest.totalSeconds,
                            intervalSeconds = latest.intervalDurationSeconds,
                            signalMode = latest.signalMode,
                            endMode = latest.endMode
                        )
                    }
                }
            }
        }
    }

    private fun syncConfigToEngine(immediatePersist: Boolean = false) {
        val state = _uiState.value
        val config = TimerConfig(
            totalMinutes = state.totalMinutes,
            totalSeconds = state.totalSeconds,
            intervalSeconds = state.intervalDurationSeconds,
            signalMode = state.signalMode,
            endMode = state.endMode,
            intervalsEnabled = state.intervalsEnabled
        )
        engine.updateConfig(config)
        persistCurrentConfigIfValid(immediate = immediatePersist)
    }

    fun onMinutesChanged(value: String) {
        if (timerSnapshot.value.state != TimerState.STOPPED) return
        val clamped = TimerInputFormatter.filterMinutes(value)
        _uiState.update { it.copy(minutesInput = clamped, errorText = null) }
        syncConfigToEngine()
    }

    fun onSecondsChanged(value: String) {
        if (timerSnapshot.value.state != TimerState.STOPPED) return
        val clamped = TimerInputFormatter.filterSeconds(value)
        _uiState.update { it.copy(secondsInput = clamped, errorText = null) }
        syncConfigToEngine()
    }

    fun onIntervalChanged(value: String) {
        if (timerSnapshot.value.state != TimerState.STOPPED || !_uiState.value.intervalsEnabled) return
        val clamped = TimerInputFormatter.filterInterval(value)
        _uiState.update { it.copy(intervalInput = clamped, errorText = null) }
        syncConfigToEngine()
    }

    private inline fun updateInputIfStopped(crossinline transform: (TimerUiState) -> TimerUiState) {
        if (timerSnapshot.value.state != TimerState.STOPPED) return
        _uiState.update { current -> transform(current).copy(errorText = null) }
        syncConfigToEngine()
    }

    @JvmOverloads
    fun incrementMinutes(step: Int = 1) = updateInputIfStopped {
        it.copy(minutesInput = TimerInputFormatter.adjustMinutes(it.totalMinutes, step))
    }

    @JvmOverloads
    fun decrementMinutes(step: Int = 1) = updateInputIfStopped {
        it.copy(minutesInput = TimerInputFormatter.adjustMinutes(it.totalMinutes, -step))
    }

    @JvmOverloads
    fun incrementSeconds(step: Int = 1) = updateInputIfStopped {
        val (newMin, newSec) = TimerInputFormatter.adjustSecondsWithMinutes(it.totalMinutes, it.totalSeconds, step)
        it.copy(minutesInput = newMin, secondsInput = newSec)
    }

    @JvmOverloads
    fun decrementSeconds(step: Int = 1) = updateInputIfStopped {
        val (newMin, newSec) = TimerInputFormatter.adjustSecondsWithMinutes(it.totalMinutes, it.totalSeconds, -step)
        it.copy(minutesInput = newMin, secondsInput = newSec)
    }

    @JvmOverloads
    fun incrementInterval(step: Int = 1) = updateInputIfStopped {
        it.copy(intervalInput = TimerInputFormatter.adjustInterval(it.intervalDurationSeconds, step))
    }

    @JvmOverloads
    fun decrementInterval(step: Int = 1) = updateInputIfStopped {
        it.copy(intervalInput = TimerInputFormatter.adjustInterval(it.intervalDurationSeconds, -step))
    }

    fun onSignalModeToggled() {
        val current = _uiState.value.signalMode
        val next = if (current == SignalMode.SOUND) SignalMode.VIBRATION else SignalMode.SOUND
        val msg = if (next == SignalMode.VIBRATION) {
            getString(R.string.mode_vibration_msg)
        } else {
            getString(R.string.mode_sound_msg)
        }
        _uiState.update {
            it.copy(
                signalMode = next,
                snackbarMessage = msg,
                lastDeletedPreset = null
            )
        }
        prefs.lastSignalMode = next
        engine.setSignalMode(next)
        if (next == SignalMode.VIBRATION) {
            engine.triggerTestVibration()
        }
    }

    fun onIntervalsToggled(enabled: Boolean) {
        if (timerSnapshot.value.state != TimerState.STOPPED) return
        _uiState.update { it.copy(intervalsEnabled = enabled, errorText = null) }
        prefs.intervalsEnabled = enabled
        syncConfigToEngine(immediatePersist = true)
    }

    fun onEndModeToggled() {
        if (timerSnapshot.value.state != TimerState.STOPPED || !_uiState.value.intervalsEnabled) return
        val current = _uiState.value.endMode
        val next = if (current == EndMode.INDEPENDENT) EndMode.ALIGNMENT else EndMode.INDEPENDENT
        _uiState.update { it.copy(endMode = next) }
        prefs.lastEndMode = next
        engine.setEndMode(next)
    }

    /**
     * Cycles between System, Light, and Dark mode in sequence:
     * SYSTEM -> LIGHT -> DARK -> SYSTEM
     */
    fun toggleTheme() {
        val currentPref = _uiState.value.themePreference
        val (nextPref, message) = when (currentPref) {
            PreferencesManager.THEME_SYSTEM -> Pair(PreferencesManager.THEME_LIGHT, getString(R.string.theme_light_msg))
            PreferencesManager.THEME_LIGHT -> Pair(PreferencesManager.THEME_DARK, getString(R.string.theme_dark_msg))
            PreferencesManager.THEME_DARK -> Pair(PreferencesManager.THEME_SYSTEM, getString(R.string.theme_system_msg))
            else -> Pair(PreferencesManager.THEME_LIGHT, getString(R.string.theme_light_msg))
        }
        _uiState.update {
            it.copy(
                themePreference = nextPref,
                snackbarMessage = message,
                lastDeletedPreset = null
            )
        }
        prefs.themeMode = nextPref
    }

    fun onStartClicked() {
        val state = _uiState.value
        if (state.isIntervalTooLarge) {
            _uiState.update {
                it.copy(errorText = getString(R.string.error_small_greater_or_equal))
            }
            return
        }
        if (state.isZeroDuration) {
            _uiState.update {
                it.copy(errorText = getString(if (state.intervalsEnabled) R.string.error_zero_duration else R.string.error_zero_total_duration))
            }
            return
        }
        _uiState.update {
            it.copy(
                minutesInput = state.totalMinutes.toString(),
                secondsInput = "%02d".format(state.totalSeconds),
                intervalInput = state.intervalDurationSeconds.toString(),
                errorText = null
            )
        }
        syncConfigToEngine(immediatePersist = true)
        engine.start()
    }

    fun onPauseClicked() = engine.pause()

    fun onResumeClicked() = engine.resume()

    fun onStopClicked() = engine.stop()

    fun openSaveDialog() {
        _uiState.update { it.copy(isSaveDialogOpen = true, presetNameInput = "", conflictingPreset = null) }
    }

    fun dismissSaveDialog() {
        _uiState.update { it.copy(isSaveDialogOpen = false) }
    }

    fun onPresetNameChanged(name: String) {
        val clamped = if (name.length > 35) name.take(35) else name
        _uiState.update { it.copy(presetNameInput = clamped) }
    }

    fun confirmSavePreset() {
        val state = _uiState.value
        val name = state.presetNameInput
        val total = state.totalDurationSeconds
        val interval = if (state.intervalsEnabled) state.intervalDurationSeconds else 0

        viewModelScope.launch {
            when (val result = presetSaveInteractor.handleSavePreset(name, total, interval, state.signalMode, state.endMode, state.intervalsEnabled)) {
                is PresetSaveResult.Error -> {
                    val msg = if (result.isZeroDuration) {
                        getString(if (state.intervalsEnabled) R.string.error_zero_duration else R.string.error_zero_total_duration)
                    } else {
                        getString(R.string.error_small_greater_or_equal)
                    }
                    _uiState.update { it.copy(isSaveDialogOpen = false, snackbarMessage = msg) }
                }
                is PresetSaveResult.Conflict -> {
                    _uiState.update { it.copy(isSaveDialogOpen = false, conflictingPreset = result.existing) }
                }
                is PresetSaveResult.Saved -> {
                    val msg = if (result.wasUpdated) {
                        getString(R.string.timer_updated_success)
                    } else {
                        getString(R.string.timer_saved_success)
                    }
                    _uiState.update { it.copy(isSaveDialogOpen = false, snackbarMessage = msg, lastDeletedPreset = null) }
                }
            }
        }
    }

    fun confirmOverwritePreset() {
        val state = _uiState.value
        val conflict = state.conflictingPreset ?: return
        val name = state.presetNameInput.trim().ifBlank { conflict.name }

        viewModelScope.launch {
            presetSaveInteractor.overwrite(
                conflict.id,
                name,
                state.totalDurationSeconds,
                if (state.intervalsEnabled) state.intervalDurationSeconds else 0,
                state.signalMode,
                state.endMode
            )
            _uiState.update {
                it.copy(
                    conflictingPreset = null,
                    snackbarMessage = getString(R.string.timer_overwritten_success),
                    lastDeletedPreset = null
                )
            }
        }
    }

    fun savePresetAsCopy() {
        val state = _uiState.value
        val conflict = state.conflictingPreset
        val baseName = state.presetNameInput.trim().ifBlank { conflict?.name ?: "" }

        viewModelScope.launch {
            val (_, uniqueName) = presetSaveInteractor.saveAsCopy(
                baseName,
                state.totalDurationSeconds,
                if (state.intervalsEnabled) state.intervalDurationSeconds else 0,
                state.signalMode,
                state.endMode
            )
            _uiState.update {
                it.copy(
                    conflictingPreset = null,
                    snackbarMessage = getString(R.string.timer_saved_as_copy, uniqueName),
                    lastDeletedPreset = null
                )
            }
        }
    }

    fun changePresetName() {
        _uiState.update {
            it.copy(
                conflictingPreset = null,
                isSaveDialogOpen = true
            )
        }
    }

    fun dismissOverwriteWarning() {
        _uiState.update {
            it.copy(conflictingPreset = null)
        }
    }

    fun openSavedSheet() {
        _uiState.update { it.copy(isSavedSheetOpen = true) }
    }

    fun dismissSavedSheet() {
        _uiState.update { it.copy(isSavedSheetOpen = false) }
    }

    fun loadPreset(preset: SavedPreset) {
        if (timerSnapshot.value.state != TimerState.STOPPED) return

        val mins = preset.totalSeconds / 60
        val secs = preset.totalSeconds % 60
        val sigMode = preset.getParsedSignalMode()
        val endMode = preset.getParsedEndMode()

        _uiState.update {
            it.copy(
                minutesInput = mins.toString(),
                secondsInput = "%02d".format(secs),
                intervalInput = if (preset.intervalSeconds > 0) preset.intervalSeconds.toString() else it.intervalInput,
                intervalsEnabled = preset.intervalSeconds > 0,
                signalMode = sigMode,
                endMode = endMode,
                isSavedSheetOpen = false,
                errorText = null,
                snackbarMessage = getString(R.string.loaded_timer_prefix, preset.getDisplayTitle()),
                lastDeletedPreset = null
            )
        }

        prefs.intervalsEnabled = _uiState.value.intervalsEnabled
        syncConfigToEngine(immediatePersist = true)
    }

    fun deletePreset(preset: SavedPreset) {
        viewModelScope.launch {
            repo.deletePreset(preset)
            _uiState.update {
                it.copy(
                    lastDeletedPreset = preset,
                    snackbarMessage = getString(R.string.timer_deleted_success)
                )
            }
        }
    }

    fun undoDeletePreset() {
        val preset = _uiState.value.lastDeletedPreset ?: return
        viewModelScope.launch {
            repo.restorePreset(preset)
            _uiState.update {
                it.copy(
                    lastDeletedPreset = null,
                    snackbarMessage = getString(R.string.timer_restored_success)
                )
            }
        }
    }

    fun dismissSnackbar() {
        _uiState.update {
            it.copy(
                snackbarMessage = null,
                lastDeletedPreset = null
            )
        }
    }

    fun dismissBatteryPrompt() {
        _uiState.update { it.copy(showBatteryPrompt = false) }
        prefs.isBatteryDialogDismissed = true
    }

    fun updateBatteryStatus(isIgnored: Boolean) {
        _uiState.update {
            if (it.isBatteryIgnored != isIgnored) {
                it.copy(isBatteryIgnored = isIgnored)
            } else {
                it
            }
        }
    }

    val isNotificationPermissionRequested: Boolean
        get() = prefs.isNotificationPermissionRequested

    fun setNotificationPermissionRequested(requested: Boolean) {
        prefs.isNotificationPermissionRequested = requested
    }

    fun onNotificationPermissionDenied() {
        _uiState.update {
            it.copy(snackbarMessage = getString(R.string.permission_rationale))
        }
    }

    fun flushPendingPersist() {
        persistDebounceJob?.cancel()
        persistDebounceJob = null
        val state = _uiState.value
        if (state.totalDurationSeconds > 0 && (!state.intervalsEnabled || state.intervalDurationSeconds > 0)) {
            prefs.saveTimerConfig(
                totalMinutes = state.totalMinutes,
                totalSeconds = state.totalSeconds,
                intervalSeconds = state.intervalDurationSeconds,
                signalMode = state.signalMode,
                endMode = state.endMode
            )
        }
    }

    override fun onCleared() {
        flushPendingPersist()
        super.onCleared()
    }

    companion object {
        fun provideFactory(
            application: Application,
            prefs: PreferencesManager,
            repo: PresetRepository,
            engine: TimerEngine
        ): androidx.lifecycle.ViewModelProvider.Factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(TimerViewModel::class.java)) {
                    return TimerViewModel(application, prefs, repo, engine) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
