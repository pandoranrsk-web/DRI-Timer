package com.dritimer.app.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.dritimer.app.DriTimerApp
import com.dritimer.app.MainActivity
import com.dritimer.app.R
import com.dritimer.app.model.TimerSnapshot
import com.dritimer.app.model.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TimerService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var collectorJob: Job? = null
    private var lastReportedRemainingSec: Long = -1L
    private var lastReportedIntervalRemainingSec: Long = -1L
    private var lastReportedState: TimerState? = null
    private var lastReportedSegment: Int = -1
    private var isForegroundActive: Boolean = false
    private val notificationManager: android.app.NotificationManager? by lazy {
        getSystemService(NOTIFICATION_SERVICE) as? android.app.NotificationManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val currentSnapshot = (application as? DriTimerApp)?.timerEngine?.snapshot?.value
        val initialState = if (currentSnapshot?.state == TimerState.PAUSED) TimerState.PAUSED else TimerState.RUNNING
        startForegroundWithInitialNotification(initialState)
        observeTimerEngine()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val engine = (application as? DriTimerApp)?.timerEngine

        when (action) {
            ACTION_START, null -> {
                val currentSnapshot = engine?.snapshot?.value
                val isTimerActive = currentSnapshot?.let { it.state == TimerState.RUNNING || it.state == TimerState.PAUSED } ?: false

                if (!isTimerActive && action == null) {
                    stopServiceInternal()
                    return START_NOT_STICKY
                }

                if (!isForegroundActive) {
                    startForegroundWithInitialNotification(currentSnapshot?.state ?: TimerState.RUNNING)
                }
                if (collectorJob == null || collectorJob?.isActive == false) {
                    observeTimerEngine()
                }
                if (currentSnapshot != null && currentSnapshot.state != TimerState.STOPPED) {
                    updateNotification(currentSnapshot, force = true)
                }
            }
            ACTION_PAUSE -> {
                if (!isForegroundActive) {
                    startForegroundWithInitialNotification(TimerState.PAUSED)
                }
                if (collectorJob == null || collectorJob?.isActive == false) {
                    observeTimerEngine()
                }
                engine?.pause()
            }
            ACTION_RESUME -> {
                if (!isForegroundActive) {
                    startForegroundWithInitialNotification(TimerState.RUNNING)
                }
                if (collectorJob == null || collectorJob?.isActive == false) {
                    observeTimerEngine()
                }
                engine?.resume()
            }
            ACTION_STOP -> {
                engine?.stop()
                stopServiceInternal()
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                engine?.stop()
                stopServiceInternal()
                return START_NOT_STICKY
            }
        }

        val isTimerActive = engine?.snapshot?.value?.let { it.state == TimerState.RUNNING || it.state == TimerState.PAUSED } ?: false
        return if (isTimerActive) START_STICKY else START_NOT_STICKY
    }

    private fun startForegroundWithInitialNotification(initialState: TimerState = TimerState.RUNNING) {
        val subText = if (initialState == TimerState.PAUSED) {
            getString(R.string.notification_paused)
        } else {
            getString(R.string.notification_running)
        }
        val notification = buildNotification(
            totalTimeStr = "--:--",
            subTextStr = subText,
            state = initialState
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundActive = true
        } catch (e: Exception) {
            android.util.Log.e("TimerService", "Failed to startForeground: ${e.message}", e)
            isForegroundActive = false
            stopSelf()
        }
    }

    private fun observeTimerEngine() {
        collectorJob?.cancel()
        collectorJob = serviceScope.launch {
            val engine = (application as? DriTimerApp)?.timerEngine ?: return@launch
            engine.snapshot.collectLatest { snapshot ->
                if (snapshot.state == TimerState.STOPPED) {
                    stopServiceInternal()
                } else {
                    updateNotification(snapshot, force = false)
                }
            }
        }
    }

    private fun updateNotification(snapshot: TimerSnapshot, force: Boolean) {
        val remainingSec = snapshot.totalRemainingSeconds
        val intervalRemainingSec = snapshot.intervalRemainingSeconds
        val state = snapshot.state
        val currentSegment = (snapshot.completedSegments + 1).coerceAtMost(snapshot.totalSegments)

        // Throttle updates: only update notification if second changed, interval changed, state changed, segment changed, or force=true
        if (!force && remainingSec == lastReportedRemainingSec && intervalRemainingSec == lastReportedIntervalRemainingSec && state == lastReportedState && currentSegment == lastReportedSegment) {
            return
        }

        lastReportedRemainingSec = remainingSec
        lastReportedIntervalRemainingSec = intervalRemainingSec
        lastReportedState = state
        lastReportedSegment = currentSegment

        val totalMins = remainingSec / 60
        val totalSecs = remainingSec % 60
        val timeDisplay = "%02d:%02d".format(totalMins, totalSecs)

        val intMins = intervalRemainingSec / 60
        val intSecs = intervalRemainingSec % 60
        val intervalDisplay = "%02d:%02d".format(intMins, intSecs)

        val statusText = if (state == TimerState.PAUSED) {
            getString(R.string.notification_paused)
        } else {
            getString(R.string.notification_running)
        }

        val detailsText = if (!snapshot.intervalsEnabled) statusText else getString(
            R.string.notification_details_format,
            statusText,
            intervalDisplay,
            currentSegment,
            snapshot.totalSegments
        )

        val notification = buildNotification(
            totalTimeStr = timeDisplay,
            subTextStr = detailsText,
            state = state
        )

        try {
            notificationManager?.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            android.util.Log.w("TimerService", "Failed to update notification: ${e.message}")
        }
    }

    private fun buildNotification(
        totalTimeStr: String,
        subTextStr: String,
        state: TimerState
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TimerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, DriTimerApp.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(getString(R.string.notification_title_format, totalTimeStr))
            .setContentText(subTextStr)
            .setOngoing(state == TimerState.RUNNING || state == TimerState.PAUSED)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ALARM)

        if (state == TimerState.RUNNING) {
            val pauseIntent = PendingIntent.getService(
                this,
                2,
                Intent(this, TimerService::class.java).apply { action = ACTION_PAUSE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.action_pause),
                pauseIntent
            )
        } else if (state == TimerState.PAUSED) {
            val resumeIntent = PendingIntent.getService(
                this,
                3,
                Intent(this, TimerService::class.java).apply { action = ACTION_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                android.R.drawable.ic_media_play,
                getString(R.string.action_resume),
                resumeIntent
            )
        }

        builder.addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            getString(R.string.action_stop),
            stopIntent
        )

        return builder.build()
    }

    private fun stopServiceInternal() {
        isForegroundActive = false
        collectorJob?.cancel()
        collectorJob = null
        lastReportedRemainingSec = -1L
        lastReportedIntervalRemainingSec = -1L
        lastReportedState = null
        lastReportedSegment = -1
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val engine = (application as? DriTimerApp)?.timerEngine
        // Keep foreground service and timer running if an interval workout is active or paused.
        // Only stop service if the timer is already stopped.
        if (engine?.snapshot?.value?.state == TimerState.STOPPED) {
            stopServiceInternal()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        isForegroundActive = false
        collectorJob?.cancel()
        collectorJob = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        try {
            notificationManager?.cancel(NOTIFICATION_ID)
        } catch (ignored: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.dritimer.app.ACTION_START"
        const val ACTION_PAUSE = "com.dritimer.app.ACTION_PAUSE"
        const val ACTION_RESUME = "com.dritimer.app.ACTION_RESUME"
        const val ACTION_STOP = "com.dritimer.app.ACTION_STOP"
        const val ACTION_STOP_SERVICE = "com.dritimer.app.ACTION_STOP_SERVICE"

        fun start(context: Context) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_START
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                    android.util.Log.w("TimerService", "ForegroundService start restricted by OS background policies: ${e.message}")
                } else {
                    android.util.Log.e("TimerService", "Failed to start TimerService: ${e.message}", e)
                }
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, TimerService::class.java))
            } catch (e: Exception) {
                android.util.Log.e("TimerService", "Failed to stop TimerService: ${e.message}", e)
            }
        }
    }
}
