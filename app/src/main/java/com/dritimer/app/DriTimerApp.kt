package com.dritimer.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.dritimer.app.data.AppDatabase
import com.dritimer.app.data.PreferencesManager
import com.dritimer.app.data.PresetRepository
import com.dritimer.app.engine.TimerEngine

class DriTimerApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var presetRepository: PresetRepository
        private set

    lateinit var preferencesManager: PreferencesManager
        private set

    lateinit var timerEngine: TimerEngine
        private set

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        database = AppDatabase.getInstance(this)
        presetRepository = PresetRepository(database.savedPresetDao())
        preferencesManager = PreferencesManager(this)
        timerEngine = TimerEngine(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "dri_timer_active_channel"
    }
}
