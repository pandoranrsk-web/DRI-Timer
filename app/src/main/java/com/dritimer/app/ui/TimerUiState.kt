package com.dritimer.app.ui

import com.dritimer.app.data.PreferencesManager
import com.dritimer.app.data.SavedPreset
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode
import com.dritimer.app.model.TimerConfig

data class TimerUiState(
    val minutesInput: String = "5",
    val secondsInput: String = "00",
    val intervalInput: String = "20",
    val intervalsEnabled: Boolean = true,
    val signalMode: SignalMode = SignalMode.SOUND,
    val endMode: EndMode = EndMode.INDEPENDENT,
    val themePreference: String = PreferencesManager.THEME_SYSTEM,
    val isSavedSheetOpen: Boolean = false,
    val isSaveDialogOpen: Boolean = false,
    val presetNameInput: String = "",
    val conflictingPreset: SavedPreset? = null,
    val errorText: String? = null,
    val snackbarMessage: String? = null,
    val lastDeletedPreset: SavedPreset? = null,
    val showBatteryPrompt: Boolean = false,
    val isBatteryIgnored: Boolean = false
) {
    val totalMinutes: Int
        get() = minutesInput.toIntOrNull() ?: 0

    val totalSeconds: Int
        get() = secondsInput.toIntOrNull() ?: 0

    val totalDurationSeconds: Int
        get() = totalMinutes * 60 + totalSeconds

    val intervalDurationSeconds: Int
        get() = intervalInput.toIntOrNull() ?: 0

    val asConfig: TimerConfig
        get() = TimerConfig(
            totalMinutes = totalMinutes,
            totalSeconds = totalSeconds,
            intervalSeconds = intervalDurationSeconds,
            signalMode = signalMode,
            endMode = endMode,
            intervalsEnabled = intervalsEnabled
        )

    val isIntervalTooLarge: Boolean
        get() = asConfig.isIntervalTooLarge

    val isZeroDuration: Boolean
        get() = totalDurationSeconds <= 0 || (intervalsEnabled && intervalDurationSeconds <= 0)

    val canStart: Boolean
        get() = asConfig.isValid
}
