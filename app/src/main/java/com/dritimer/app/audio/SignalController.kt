package com.dritimer.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.dritimer.app.model.SignalMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SignalController(context: Context) {

    private val appContext: Context = context.applicationContext ?: context
    private val supervisorJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + supervisorJob)
    private val toneLock = Any()
    private val signalLock = Any()

    // Direct system vibrator (works on ALL Android versions from API 1 to 35+)
    private val directVibrator: Vibrator? by lazy {
        try {
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } catch (e: Exception) {
            null
        }
    }

    // VibratorManager on Android 12+
    private val vibratorManager: VibratorManager? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    // Manager default vibrator
    private val managerVibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                vibratorManager?.defaultVibrator
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private val audioManager: AudioManager? by lazy {
        try {
            appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        } catch (e: Exception) {
            null
        }
    }

    @Volatile
    private var activeStreamType: Int = AudioManager.STREAM_ALARM

    private fun isAlarmVolumeZero(): Boolean {
        return try {
            val vol = audioManager?.getStreamVolume(activeStreamType) ?: 0
            vol == 0
        } catch (e: Exception) {
            false
        }
    }

    private var toneGenerator: ToneGenerator? = null

    @Volatile
    private var currentSignalJob: Job? = null

    @Volatile
    private var toneReleaseJob: Job? = null

    private fun getOrCreateToneGenerator(): ToneGenerator? {
        synchronized(toneLock) {
            toneReleaseJob?.cancel()
            toneReleaseJob = null
            if (toneGenerator == null) {
                initToneGenerator()
            }
            return toneGenerator
        }
    }

    private fun scheduleToneGeneratorAutoRelease(delayMs: Long = 180_000L) {
        synchronized(toneLock) {
            toneReleaseJob?.cancel()
            toneReleaseJob = scope.launch {
                delay(delayMs)
                if (isActive) {
                    releaseToneGenerator()
                }
            }
        }
    }

    private fun initToneGenerator() {
        var newGen: ToneGenerator? = null
        var newStream = AudioManager.STREAM_ALARM
        try {
            // ToneGenerator volume is 0-100% of stream max. Pass MAX_VOLUME (100) so
            // Android OS stream volume is not multiplied twice (avoiding quadratic attenuation).
            newGen = ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME)
            newStream = AudioManager.STREAM_ALARM
        } catch (e: Exception) {
            try {
                newGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, ToneGenerator.MAX_VOLUME)
                newStream = AudioManager.STREAM_NOTIFICATION
            } catch (ignored: Exception) {
                newGen = null
            }
        }

        val oldGen: ToneGenerator?
        synchronized(toneLock) {
            oldGen = toneGenerator
            toneGenerator = newGen
            activeStreamType = newStream
        }
        try {
            oldGen?.release()
        } catch (ignored: Exception) {
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            managerVibrator ?: directVibrator
        } else {
            directVibrator
        }
    }

    fun releaseToneGenerator() {
        synchronized(toneLock) {
            try {
                toneReleaseJob?.cancel()
                toneReleaseJob = null
                toneGenerator?.release()
                toneGenerator = null
            } catch (ignored: Exception) {
            }
        }
    }

    fun cancelActiveSignals() {
        synchronized(signalLock) {
            currentSignalJob?.cancel()
            currentSignalJob = null
        }
        synchronized(toneLock) {
            try {
                toneGenerator?.stopTone()
            } catch (ignored: Exception) {
            }
        }
        try {
            getVibrator()?.cancel()
        } catch (ignored: Exception) {
        }
    }

    fun playSmallIntervalSignal(mode: SignalMode) {
        when (mode) {
            SignalMode.SOUND -> playSmallTone()
            SignalMode.VIBRATION -> vibrateSmall()
        }
    }

    fun playPeriodEndSignal(mode: SignalMode) {
        when (mode) {
            SignalMode.SOUND -> playEndTone()
            SignalMode.VIBRATION -> vibrateEnd()
        }
    }

    private fun playSmallTone() {
        if (isAlarmVolumeZero()) {
            vibrateSmall()
            return
        }
        synchronized(signalLock) {
            currentSignalJob?.cancel()
            synchronized(toneLock) {
                try {
                    toneGenerator?.stopTone()
                } catch (ignored: Exception) {
                }
            }
            try {
                getVibrator()?.cancel()
            } catch (ignored: Exception) {
            }

            currentSignalJob = scope.launch {
                if (!isActive) return@launch
                var tonePlayed = false
                synchronized(toneLock) {
                    try {
                        val gen = getOrCreateToneGenerator()
                        if (gen != null && isActive) {
                            tonePlayed = gen.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        try {
                            initToneGenerator()
                            if (isActive) {
                                tonePlayed = getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 150) == true
                            }
                        } catch (ignored: Exception) {
                        }
                    }
                }
                if (!isActive) return@launch
                if (!tonePlayed) {
                    triggerHardwareVibration(600L)
                } else {
                    scheduleToneGeneratorAutoRelease()
                }
            }
        }
    }

    private fun playEndTone() {
        if (isAlarmVolumeZero()) {
            vibrateEnd()
            return
        }
        synchronized(signalLock) {
            currentSignalJob?.cancel()
            synchronized(toneLock) {
                try {
                    toneGenerator?.stopTone()
                } catch (ignored: Exception) {
                }
            }
            try {
                getVibrator()?.cancel()
            } catch (ignored: Exception) {
            }

            currentSignalJob = scope.launch {
                if (!isActive) return@launch
                var tonePlayed = false
                try {
                    synchronized(toneLock) {
                        val gen = getOrCreateToneGenerator()
                        if (gen != null && isActive) {
                            tonePlayed = gen.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                        }
                    }
                    if (tonePlayed) {
                        delay(220)
                        if (!isActive) return@launch
                        synchronized(toneLock) {
                            if (isActive) {
                                getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
                            }
                        }
                        delay(220)
                        if (!isActive) return@launch
                        synchronized(toneLock) {
                            if (isActive) {
                                getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 450)
                            }
                        }
                    } else {
                        triggerHardwareVibration(1600L)
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    if (!isActive) return@launch
                    try {
                        synchronized(toneLock) {
                            initToneGenerator()
                            if (isActive) {
                                tonePlayed = getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600) == true
                            }
                        }
                        if (!tonePlayed && isActive) {
                            triggerHardwareVibration(1600L)
                        }
                    } catch (ignored: Exception) {
                        if (isActive) {
                            triggerHardwareVibration(1600L)
                        }
                    }
                } finally {
                    if (isActive && tonePlayed) {
                        scheduleToneGeneratorAutoRelease()
                    }
                }
            }
        }
    }

    /**
     * Long continuous vibration for small interval (600 ms).
     * Eliminates micro-pause sensitivity for sluggish ERM motors.
     */
    fun vibrateSmall() {
        vibrateContinuous(600L)
    }

    /**
     * Extended continuous vibration for end of period (1600 ms).
     */
    fun vibrateEnd() {
        vibrateContinuous(1600L)
    }

    /**
     * Clean, tiered vibration execution matching Android platform version:
     * - Android 13+ (API 33+): Vibrator with USAGE_ALARM VibrationAttributes
     * - Android 8.0-12 (API 26-32): Vibrator with VibrationEffect and AudioAttributes
     * - Legacy (API < 26): Deprecated vibrate(ms)
     */
    fun vibrateContinuous(durationMs: Long) {
        cancelActiveSignals()
        triggerHardwareVibration(durationMs)
    }

    private fun triggerHardwareVibration(durationMs: Long) {
        val vibrator = getVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                val vAttr = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, vAttr)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                val aAttr = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, aAttr)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (e: Exception) {
            Log.w("SignalController", "Vibration failed: ${e.message}")
        }
    }

    fun release() {
        cancelActiveSignals()
        synchronized(toneLock) {
            try {
                toneReleaseJob?.cancel()
                toneReleaseJob = null
                toneGenerator?.release()
                toneGenerator = null
            } catch (ignored: Exception) {
            }
        }
        try {
            supervisorJob.cancelChildren()
        } catch (ignored: Exception) {
        }
    }
}
