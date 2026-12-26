package com.kenji.app.platform

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.kenji.app.KenjiApplication
import com.kenji.app.MainActivity
import com.kenji.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? KenjiApplication ?: return START_NOT_STICKY
        val container = app.container

        when (intent?.action) {
            ACTION_START -> {
                val kind = intent.getStringExtra(EXTRA_KIND) ?: "SOLVE"
                val subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID)
                val chapterId = intent.getStringExtra(EXTRA_CHAPTER_ID)
                val label = intent.getStringExtra(EXTRA_LABEL) ?: kind
                val note = intent.getStringExtra(EXTRA_NOTE) ?: ""
                val startedAtMs = container.clock.nowEpochMs()
                val startDateIst = container.clock.todayIst().iso

                val notification = buildNotification(label, note, startedAtMs)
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
                } catch (_: SecurityException) {
                    // Fallback: DataStore timer remains active even if OS restricts foreground start
                } catch (_: IllegalStateException) {
                    // Covers ForegroundServiceStartNotAllowedException on Android 12+
                }

                serviceScope.launch {
                    container.settingsDataStore.saveActiveTimer(
                        startedAtMs = startedAtMs,
                        kind = kind,
                        subjectId = subjectId,
                        chapterId = chapterId,
                        startDateIst = startDateIst,
                        note = note
                    )
                }
            }
            ACTION_STOP -> {
                serviceScope.launch {
                    container.settingsDataStore.clearActiveTimer()
                }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(label: String, note: String, startedAtMs: Long): Notification {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, StudyTimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, KenjiApplication.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_kenji)
            .setContentTitle("Kenji · Timer")
            .setContentText(note.trim().ifBlank { label })
            .setUsesChronometer(true)
            .setWhen(startedAtMs)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(tapPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 2001
        const val ACTION_START = "com.kenji.app.timer.START"
        const val ACTION_STOP = "com.kenji.app.timer.STOP"
        const val EXTRA_KIND = "kind"
        const val EXTRA_SUBJECT_ID = "subject_id"
        const val EXTRA_CHAPTER_ID = "chapter_id"
        const val EXTRA_LABEL = "label"
        const val EXTRA_NOTE = "note"

        fun startIntent(
            context: Context,
            kind: String,
            label: String,
            subjectId: String? = null,
            chapterId: String? = null,
            note: String = ""
        ): Intent = Intent(context, StudyTimerService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_SUBJECT_ID, subjectId)
            putExtra(EXTRA_CHAPTER_ID, chapterId)
            putExtra(EXTRA_NOTE, note)
        }

        fun stopIntent(context: Context): Intent =
            Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_STOP
            }
    }
}
