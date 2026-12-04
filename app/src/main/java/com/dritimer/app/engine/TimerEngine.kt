package com.dritimer.app.engine

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.dritimer.app.audio.SignalController
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode
import com.dritimer.app.model.TimerConfig
import com.dritimer.app.model.TimerSnapshot
import com.dritimer.app.model.TimerState
import com.dritimer.app.service.TimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

class TimerEngine(context: Context) {

    private val appContext: Context = context.applicationContext ?: context
    private val signalController = SignalController(appContext)
    private val supervisorJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + supervisorJob)
    @Volatile
    private var tickerJob: Job? = null

    private val stateLock = Any()

    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val wakeLock: PowerManager.WakeLock? by lazy {
        powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dritimer:wakelock")?.apply {
            setReferenceCounted(false)
        }
    }

    @Volatile
    private var currentConfig = TimerConfig()

    @Volatile
    private var startedRealtimeMs: Long = 0L

    @Volatile
    private var accumulatedElapsedMs: Long = 0L

    @Volatile
    private var lastFiredIntervalIndex: Int = 0

    @Volatile
    private var isFinishingPeriod: Boolean = false

    @Volatile
    private var isAppInForeground: Boolean = true

    private val _snapshot = MutableStateFlow(createInitialSnapshot(currentConfig))
    val snapshot: StateFlow<TimerSnapshot> = _snapshot.asStateFlow()

    fun setInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun updateConfig(config: TimerConfig) {
        synchronized(stateLock) {
            if (_snapshot.value.state == TimerState.STOPPED || isFinishingPeriod) {
                if (isFinishingPeriod) {
                    stop()
                }
                currentConfig = config
                _snapshot.value = createInitialSnapshot(config)
            } else {
                // Update only signal mode on the fly; endMode and duration cannot be changed while running
                currentConfig = currentConfig.copy(
                    signalMode = config.signalMode
                )
                val current = _snapshot.value
                _snapshot.value = current.copy(
                    signalMode = config.signalMode
                )
                if (config.signalMode == SignalMode.VIBRATION) {
                    signalController.releaseToneGenerator()
                }
            }
        }
    }

    fun setSignalMode(mode: SignalMode) {
        synchronized(stateLock) {
            currentConfig = currentConfig.copy(signalMode = mode)
            _snapshot.value = _snapshot.value.copy(signalMode = mode)
            if (mode == SignalMode.VIBRATION) {
                signalController.releaseToneGenerator()
            }
        }
    }

    fun triggerTestVibration() {
        signalController.vibrateSmall()
    }

    fun setEndMode(mode: EndMode) {
        synchronized(stateLock) {
            if (_snapshot.value.state == TimerState.STOPPED || isFinishingPeriod) {
                if (isFinishingPeriod) {
                    stop()
                }
                currentConfig = currentConfig.copy(endMode = mode)
                _snapshot.value = createInitialSnapshot(currentConfig)
            }
        }
    }

    fun start() {
        synchronized(stateLock) {
            if (!currentConfig.isValid) return
            if (_snapshot.value.state == TimerState.RUNNING) {
                if (isFinishingPeriod) {
                    // Preempt finishing period cleanly to allow immediate new start
                    stop()
                } else {
                    return
                }
            }

            if (_snapshot.value.state == TimerState.PAUSED) {
                resume()
                return
            }

            isFinishingPeriod = false
            accumulatedElapsedMs = 0L
            lastFiredIntervalIndex = 0
            startedRealtimeMs = SystemClock.elapsedRealtime()
            _snapshot.value = computeSnapshot(TimerState.RUNNING, 0L)

            acquireWakeLock()
            try {
                TimerService.start(appContext)
            } catch (e: Exception) {
                Log.w("TimerEngine", "Failed to start TimerService: ${e.message}", e)
            }

            startTickerLoop()
        }
    }

    fun pause() {
        synchronized(stateLock) {
            if (_snapshot.value.state != TimerState.RUNNING || isFinishingPeriod) return

            val now = SystemClock.elapsedRealtime()
            accumulatedElapsedMs += (now - startedRealtimeMs)
            tickerJob?.cancel()
            tickerJob = null

            releaseWakeLock()

            val snap = computeSnapshot(TimerState.PAUSED, accumulatedElapsedMs)
            _snapshot.value = snap
        }
    }

    fun resume() {
        synchronized(stateLock) {
            if (_snapshot.value.state != TimerState.PAUSED) return

            startedRealtimeMs = SystemClock.elapsedRealtime()
            _snapshot.value = computeSnapshot(TimerState.RUNNING, accumulatedElapsedMs)
            acquireWakeLock()
            try {
                TimerService.start(appContext)
            } catch (e: Exception) {
                Log.w("TimerEngine", "Failed to start TimerService on resume: ${e.message}", e)
            }

            startTickerLoop()
        }
    }

    fun stop() {
        synchronized(stateLock) {
            isFinishingPeriod = false
            tickerJob?.cancel()
            tickerJob = null
            releaseWakeLock()

            signalController.cancelActiveSignals()
            signalController.releaseToneGenerator()

            accumulatedElapsedMs = 0L
            startedRealtimeMs = 0L
            lastFiredIntervalIndex = 0

            _snapshot.value = createInitialSnapshot(currentConfig)

            try {
                TimerService.stop(appContext)
            } catch (e: Exception) {
                Log.w("TimerEngine", "Failed to stop TimerService: ${e.message}", e)
            }
        }
    }

    private fun startTickerLoop() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            try {
                while (isActive) {
                    val config: TimerConfig
                    val currentElapsed: Long
                    val lastFiredIndex: Int

                    synchronized(stateLock) {
                        if (_snapshot.value.state != TimerState.RUNNING || startedRealtimeMs == 0L) {
                            return@launch
                        }
                        config = currentConfig
                        val now = SystemClock.elapsedRealtime()
                        val delta = if (startedRealtimeMs > 0L) (now - startedRealtimeMs).coerceAtLeast(0L) else 0L
                        currentElapsed = accumulatedElapsedMs + delta
                        lastFiredIndex = lastFiredIntervalIndex
                    }

                    val effectiveTotalMs = config.effectiveTotalSeconds * 1000L
                    val intervalMs = if (config.intervalsEnabled) config.intervalSeconds * 1000L else 0L

                    if (currentElapsed >= effectiveTotalMs) {
                        synchronized(stateLock) {
                            if (_snapshot.value.state != TimerState.RUNNING || startedRealtimeMs == 0L) {
                                return@launch
                            }
                            isFinishingPeriod = true
                            // Show completion (00:00) with finishing indicator while alert finishes playing
                            _snapshot.value = computeSnapshot(TimerState.RUNNING, effectiveTotalMs, config, isFinishing = true)
                        }

                        signalController.playPeriodEndSignal(config.signalMode)

                        // Keep CPU awake and ForegroundService active while vibration/audio alert finishes playing
                        delay(2000L)

                        synchronized(stateLock) {
                            val isCurrentTicker = tickerJob === coroutineContext[Job]
                            if (isFinishingPeriod && isCurrentTicker) {
                                isFinishingPeriod = false
                                tickerJob = null
                                accumulatedElapsedMs = 0L
                                startedRealtimeMs = 0L
                                lastFiredIntervalIndex = 0
                                _snapshot.value = createInitialSnapshot(currentConfig)
                                signalController.releaseToneGenerator()

                                try {
                                    TimerService.stop(appContext)
                                } catch (e: Exception) {
                                    Log.w("TimerEngine", "Failed to stop TimerService on period end: ${e.message}", e)
                                }
                            }
                        }
                        break
                    }

                    if (intervalMs > 0) {
                        val currentIntervalIndex = (currentElapsed / intervalMs).toInt()
                        var shouldFireSignal = false
                        synchronized(stateLock) {
                            if (_snapshot.value.state == TimerState.RUNNING && startedRealtimeMs != 0L && !isFinishingPeriod) {
                                if (currentIntervalIndex > lastFiredIntervalIndex) {
                                    lastFiredIntervalIndex = currentIntervalIndex
                                    shouldFireSignal = true
                                }
                            }
                        }
                        if (shouldFireSignal) {
                            signalController.playSmallIntervalSignal(config.signalMode)
                        }
                    }

                    synchronized(stateLock) {
                        if (_snapshot.value.state == TimerState.RUNNING && startedRealtimeMs != 0L && !isFinishingPeriod) {
                            _snapshot.value = computeSnapshot(TimerState.RUNNING, currentElapsed, config)
                        }
                    }

                    // Adaptive delay: dynamically adapt sleep time to wake up exactly at next interval or period end
                    val msToEnd = (effectiveTotalMs - currentElapsed).coerceAtLeast(0L)
                    val currentIntervalIndex = if (intervalMs > 0) (currentElapsed / intervalMs).toInt() else 0
                    val effectiveLastFiredIndex = synchronized(stateLock) { lastFiredIntervalIndex }
                    val targetBoundaryIndex = maxOf(effectiveLastFiredIndex, currentIntervalIndex)
                    val nextIntervalMs = if (intervalMs > 0) {
                        val nextBoundaryMs = (targetBoundaryIndex + 1) * intervalMs
                        (nextBoundaryMs - currentElapsed).coerceAtLeast(0L)
                    } else msToEnd

                    val msToNextEvent = minOf(msToEnd, nextIntervalMs)
                    val tickDelay = if (isAppInForeground) {
                        minOf(msToNextEvent.coerceAtLeast(15L), 200L)
                    } else {
                        // In background, sleep up to next second boundary or next event to save battery
                        val msToNextSecond = (1000L - (currentElapsed % 1000L)).coerceIn(15L, 1000L)
                        minOf(msToNextEvent.coerceAtLeast(15L), msToNextSecond)
                    }
                    delay(tickDelay)
                }
            } finally {
                synchronized(stateLock) {
                    val isCurrentJob = tickerJob == null || tickerJob === coroutineContext[Job]
                    if (isCurrentJob) {
                        if (_snapshot.value.state != TimerState.RUNNING || !isActive) {
                            releaseWakeLock()
                        }
                    }
                }
            }
        }
    }

    private fun computeSnapshot(
        state: TimerState,
        elapsedMs: Long,
        config: TimerConfig = currentConfig,
        isFinishing: Boolean = false
    ): TimerSnapshot {
        val totalSec = config.totalDurationSeconds
        val effectiveTotalSec = config.effectiveTotalSeconds
        val effectiveTotalMs = effectiveTotalSec * 1000L
        val intervalSec = if (config.intervalsEnabled) config.intervalSeconds else 0
        val intervalMs = intervalSec * 1000L

        val remainingMs = (effectiveTotalMs - elapsedMs).coerceAtLeast(0L)
        val remainingTotalSec = ceil(remainingMs / 1000.0).toLong().coerceAtLeast(0L)

        // Safe division against division by zero
        val completedSegments = if (intervalMs > 0) (elapsedMs / intervalMs).toInt() else 0

        val segmentElapsedMs = if (intervalMs > 0) elapsedMs % intervalMs else 0L
        val segmentRemainingMs = if (intervalMs > 0) (intervalMs - segmentElapsedMs).coerceAtLeast(0L) else 0L
        val remainingIntervalSecRaw = ceil(segmentRemainingMs / 1000.0).toLong().coerceAtLeast(0L)
        val remainingIntervalSec = if (remainingTotalSec == 0L) {
            0L
        } else if (config.endMode == EndMode.INDEPENDENT && remainingTotalSec < remainingIntervalSecRaw) {
            remainingTotalSec
        } else {
            remainingIntervalSecRaw
        }

        val totalSegments = config.totalSegments

        return TimerSnapshot(
            state = state,
            totalRemainingSeconds = remainingTotalSec,
            totalDurationSeconds = totalSec,
            effectiveTotalSeconds = effectiveTotalSec,
            isAlignedRoundedUp = config.isAlignedRoundedUp,
            intervalRemainingSeconds = remainingIntervalSec,
            intervalDurationSeconds = intervalSec,
            completedSegments = completedSegments,
            totalSegments = totalSegments,
            signalMode = config.signalMode,
            endMode = config.endMode,
            intervalsEnabled = config.intervalsEnabled,
            elapsedMillis = elapsedMs,
            isFinishing = isFinishing
        )
    }

    private fun createInitialSnapshot(config: TimerConfig): TimerSnapshot {
        val totalSec = config.totalDurationSeconds
        val effectiveTotalSec = config.effectiveTotalSeconds
        val intervalSec = if (config.intervalsEnabled) config.intervalSeconds else 0
        val totalSegments = config.totalSegments

        return TimerSnapshot(
            state = TimerState.STOPPED,
            totalRemainingSeconds = effectiveTotalSec.toLong(),
            totalDurationSeconds = totalSec,
            effectiveTotalSeconds = effectiveTotalSec,
            isAlignedRoundedUp = config.isAlignedRoundedUp,
            intervalRemainingSeconds = intervalSec.toLong(),
            intervalDurationSeconds = intervalSec,
            completedSegments = 0,
            totalSegments = totalSegments,
            signalMode = config.signalMode,
            endMode = config.endMode,
            intervalsEnabled = config.intervalsEnabled,
            elapsedMillis = 0L
        )
    }

    private fun acquireWakeLock() {
        synchronized(stateLock) {
            try {
                val remainingMs = (currentConfig.effectiveTotalSeconds * 1000L) - accumulatedElapsedMs
                // Clamp safe timeout: remaining time + 60s, capped between 30s and 4 hours (covers max 180 min timers)
                val safeTimeout = (remainingMs + 60_000L).coerceIn(30_000L, 14_400_000L)
                wakeLock?.acquire(safeTimeout)
            } catch (e: Exception) {
            }
        }
    }

    private fun releaseWakeLock() {
        synchronized(stateLock) {
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock?.release()
                }
            } catch (e: Exception) {
            }
        }
    }

    fun release() {
        stop()
        releaseWakeLock()
        signalController.release()
        try {
            supervisorJob.cancelChildren()
        } catch (ignored: Exception) {
        }
    }
}
