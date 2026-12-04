package com.dritimer.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode

class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("dri_timer_preferences", Context.MODE_PRIVATE)

    @Volatile
    private var cachedThemeMode: String = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM

    @Volatile
    private var cachedTotalMinutes: Int = prefs.getInt(KEY_TOTAL_MINUTES, 5)

    @Volatile
    private var cachedTotalSeconds: Int = prefs.getInt(KEY_TOTAL_SECONDS, 0)

    @Volatile
    private var cachedIntervalSeconds: Int = prefs.getInt(KEY_INTERVAL_SECONDS, 20)

    @Volatile
    private var cachedSignalMode: SignalMode = try {
        SignalMode.valueOf(prefs.getString(KEY_SIGNAL_MODE, SignalMode.SOUND.name) ?: SignalMode.SOUND.name)
    } catch (e: Exception) {
        SignalMode.SOUND
    }

    @Volatile
    private var cachedEndMode: EndMode = try {
        EndMode.valueOf(prefs.getString(KEY_END_MODE, EndMode.INDEPENDENT.name) ?: EndMode.INDEPENDENT.name)
    } catch (e: Exception) {
        EndMode.INDEPENDENT
    }

    @Volatile
    private var cachedBatteryDialogDismissed: Boolean = prefs.getBoolean(KEY_BATTERY_DIALOG_DISMISSED, false)

    @Volatile
    private var cachedNotificationPermissionRequested: Boolean = prefs.getBoolean(KEY_NOTIFICATION_REQUESTED, false)

    var themeMode: String
        get() = cachedThemeMode
        set(value) {
            cachedThemeMode = value
            prefs.edit().putString(KEY_THEME_MODE, value).apply()
        }

    var lastTotalMinutes: Int
        get() = cachedTotalMinutes
        set(value) {
            cachedTotalMinutes = value
            prefs.edit().putInt(KEY_TOTAL_MINUTES, value).apply()
        }

    var lastTotalSeconds: Int
        get() = cachedTotalSeconds
        set(value) {
            cachedTotalSeconds = value
            prefs.edit().putInt(KEY_TOTAL_SECONDS, value).apply()
        }

    var lastIntervalSeconds: Int
        get() = cachedIntervalSeconds
        set(value) {
            cachedIntervalSeconds = value
            prefs.edit().putInt(KEY_INTERVAL_SECONDS, value).apply()
        }

    var intervalsEnabled: Boolean
        get() = prefs.getBoolean("intervals_enabled", true)
        set(value) { prefs.edit { putBoolean("intervals_enabled", value) } }

    var lastSignalMode: SignalMode
        get() = cachedSignalMode
        set(value) {
            cachedSignalMode = value
            prefs.edit().putString(KEY_SIGNAL_MODE, value.name).apply()
        }

    var lastEndMode: EndMode
        get() = cachedEndMode
        set(value) {
            cachedEndMode = value
            prefs.edit().putString(KEY_END_MODE, value.name).apply()
        }

    var isBatteryDialogDismissed: Boolean
        get() = cachedBatteryDialogDismissed
        set(value) {
            cachedBatteryDialogDismissed = value
            prefs.edit().putBoolean(KEY_BATTERY_DIALOG_DISMISSED, value).apply()
        }

    var isNotificationPermissionRequested: Boolean
        get() = cachedNotificationPermissionRequested
        set(value) {
            cachedNotificationPermissionRequested = value
            prefs.edit().putBoolean(KEY_NOTIFICATION_REQUESTED, value).apply()
        }

    fun saveTimerConfig(
        totalMinutes: Int,
        totalSeconds: Int,
        intervalSeconds: Int,
        signalMode: SignalMode? = null,
        endMode: EndMode? = null
    ) {
        cachedTotalMinutes = totalMinutes
        cachedTotalSeconds = totalSeconds
        cachedIntervalSeconds = intervalSeconds
        if (signalMode != null) cachedSignalMode = signalMode
        if (endMode != null) cachedEndMode = endMode

        prefs.edit {
            putInt(KEY_TOTAL_MINUTES, totalMinutes)
            putInt(KEY_TOTAL_SECONDS, totalSeconds)
            putInt(KEY_INTERVAL_SECONDS, intervalSeconds)
            if (signalMode != null) {
                putString(KEY_SIGNAL_MODE, signalMode.name)
            }
            if (endMode != null) {
                putString(KEY_END_MODE, endMode.name)
            }
        }
    }

    companion object {
        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"

        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_TOTAL_MINUTES = "key_total_minutes"
        private const val KEY_TOTAL_SECONDS = "key_total_seconds"
        private const val KEY_INTERVAL_SECONDS = "key_interval_seconds"
        private const val KEY_SIGNAL_MODE = "key_signal_mode"
        private const val KEY_END_MODE = "key_end_mode"
        private const val KEY_BATTERY_DIALOG_DISMISSED = "key_battery_dialog_dismissed"
        private const val KEY_NOTIFICATION_REQUESTED = "key_notification_requested"
    }
}
