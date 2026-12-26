package com.kenji.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.kenji.app.data.sync.SyncWorker
import com.kenji.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class KenjiApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        SyncWorker.schedulePeriodic(this)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { container.scheduleAlarmScheduler.rescheduleAll() }
        }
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

        val scheduleChannel = NotificationChannel(
            CHANNEL_SCHEDULE,
            "Study Schedule",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders for scheduled CBSE and language study blocks"
        }

        nm.createNotificationChannels(listOf(timerChannel, deadlineChannel, scheduleChannel))
    }

    companion object {
        const val CHANNEL_TIMER = "kenji_timer"
        const val CHANNEL_DEADLINES = "kenji_deadlines"
        const val CHANNEL_SCHEDULE = "kenji_schedule"
    }
}
