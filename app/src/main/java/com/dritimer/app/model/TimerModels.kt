package com.dritimer.app.model

enum class SignalMode {
    SOUND,
    VIBRATION
}

enum class EndMode {
    INDEPENDENT,
    ALIGNMENT
}

enum class TimerState {
    STOPPED,
    RUNNING,
    PAUSED
}

data class TimerConfig(
    val totalMinutes: Int = 5,
    val totalSeconds: Int = 0,
    val intervalSeconds: Int = 20,
    val signalMode: SignalMode = SignalMode.SOUND,
    val endMode: EndMode = EndMode.INDEPENDENT,
    val intervalsEnabled: Boolean = true
) {
    val totalDurationSeconds: Int
        get() = totalMinutes * 60 + totalSeconds

    val effectiveTotalSeconds: Int
        get() {
            val total = totalDurationSeconds
            val interval = intervalSeconds
            if (!intervalsEnabled || interval <= 0 || total <= 0) return total
            if (endMode == EndMode.ALIGNMENT) {
                val rem = total % interval
                return if (rem == 0) total else total + (interval - rem)
            }
            return total
        }

    val isAlignedRoundedUp: Boolean
        get() {
            if (!intervalsEnabled || endMode != EndMode.ALIGNMENT) return false
            val total = totalDurationSeconds
            val interval = intervalSeconds
            if (interval <= 0 || total <= 0) return false
            return (total % interval) != 0
        }

    val totalSegments: Int
        get() = if (!intervalsEnabled) 0 else if (endMode == EndMode.ALIGNMENT) {
            if (intervalSeconds > 0 && effectiveTotalSeconds > 0) (effectiveTotalSeconds / intervalSeconds).coerceAtLeast(1) else 1
        } else {
            if (intervalSeconds > 0 && totalDurationSeconds > 0) ((totalDurationSeconds + intervalSeconds - 1) / intervalSeconds).coerceAtLeast(1) else 1
        }

    val isValid: Boolean
        get() {
            val total = totalDurationSeconds
            val interval = intervalSeconds
            return total > 0 && (!intervalsEnabled || (interval > 0 && interval < total))
        }

    val isIntervalTooLarge: Boolean
        get() {
            val total = totalDurationSeconds
            val interval = intervalSeconds
            return intervalsEnabled && total > 0 && interval > 0 && interval >= total
        }
}

data class TimerSnapshot(
    val state: TimerState = TimerState.STOPPED,
    val totalRemainingSeconds: Long = 300L,
    val totalDurationSeconds: Int = 300,
    val effectiveTotalSeconds: Int = 300,
    val isAlignedRoundedUp: Boolean = false,
    val intervalRemainingSeconds: Long = 20L,
    val intervalDurationSeconds: Int = 20,
    val completedSegments: Int = 0,
    val totalSegments: Int = 15,
    val signalMode: SignalMode = SignalMode.SOUND,
    val endMode: EndMode = EndMode.INDEPENDENT,
    val elapsedMillis: Long = 0L,
    val intervalsEnabled: Boolean = true,
    val isFinishing: Boolean = false
)

object TimeFormatter {
    fun formatDisplayTime(totalSeconds: Int): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0)
        val mins = safeSeconds / 60
        val secs = safeSeconds % 60
        return "%d:%02d".format(mins, secs)
    }

    fun formatPresetParams(totalSeconds: Int, intervalSeconds: Int): String {
        return if (intervalSeconds == 0) formatDisplayTime(totalSeconds)
        else "${formatDisplayTime(totalSeconds)} / ${intervalSeconds.coerceAtLeast(0)}s"
    }
}
