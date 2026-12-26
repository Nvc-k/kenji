package com.kenji.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.kenji.app.data.sync.SyncWorker
import com.kenji.app.di.AppContainer

class KenjiApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        SyncWorker.schedulePeriodic(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Study Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ongoing chronometer for active study and mock exam sessions"
            setShowBadge(false)
        }

        val deadlineChannel = NotificationChannel(
            CHANNEL_DEADLINES,
            "CBSE Deadlines",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Escalating reminders for CBSE Supplementary & Private Candidate windows"
        }

        nm.createNotificationChannels(listOf(timerChannel, deadlineChannel))
    }

    companion object {
        const val CHANNEL_TIMER = "kenji_timer"
        const val CHANNEL_DEADLINES = "kenji_deadlines"
    }
}
