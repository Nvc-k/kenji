package com.kenji.app.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.kenji.app.KenjiApplication
import com.kenji.app.MainActivity
import com.kenji.app.R
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DeadlineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? KenjiApplication ?: return
        val container = app.container

        when (action) {
            ACTION_DEADLINE_PING -> {
                val windowName = intent.getStringExtra(EXTRA_WINDOW_GROUP)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "CBSE Deadline Check"
                val deadlineId = intent.getStringExtra(EXTRA_DEADLINE_ID) ?: "deadline"
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val window = windowName?.let { runCatching { DeadlineWindow.valueOf(it) }.getOrNull() }
                        val todayIst = container.clock.todayIst()
                        val severity = window?.let { container.deadlineCalculator.evaluateSeverity(it, todayIst) }
                            ?: DeadlineSeverity.PING
                        if (severity != DeadlineSeverity.NONE) {
                            postDeadlineNotification(context, deadlineId, title, severity)
                        }
                        container.deadlineAlarmScheduler.rescheduleAll()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        container.deadlineAlarmScheduler.rescheduleAll()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun postDeadlineNotification(
        context: Context,
        deadlineId: String,
        title: String,
        severity: DeadlineSeverity
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            deadlineId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefix = when (severity) {
            DeadlineSeverity.FINAL_CHECK -> "FINAL CHECK"
            DeadlineSeverity.RED_ALERT -> "RED ALERT"
            DeadlineSeverity.PING -> "Deadline Reminder"
            DeadlineSeverity.HEADS_UP -> "Heads Up"
            DeadlineSeverity.NONE -> return
        }

        val notification = NotificationCompat.Builder(context, KenjiApplication.CHANNEL_DEADLINES)
            .setSmallIcon(R.drawable.ic_stat_kenji)
            .setContentTitle("$prefix · $title")
            .setContentText("Open Kenji to verify your CBSE form checklist.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(deadlineId.hashCode(), notification)
    }

    companion object {
        const val ACTION_DEADLINE_PING = "com.kenji.app.ACTION_DEADLINE_PING"
        const val EXTRA_DEADLINE_ID = "deadline_id"
        const val EXTRA_WINDOW_GROUP = "window_group"
        const val EXTRA_TITLE = "title"
    }
}
