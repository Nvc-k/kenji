package com.kenji.app.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kenji.app.data.local.dao.DeadlineDao
import com.kenji.domain.engine.DeadlineCalculator
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import java.time.LocalTime
import java.time.ZonedDateTime

class DeadlineAlarmScheduler(
    private val context: Context,
    private val deadlineDao: DeadlineDao,
    private val deadlineCalculator: DeadlineCalculator,
    private val clock: IstClock
) {
    suspend fun rescheduleAll() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val todayIst = clock.todayIst()
        val nowMs = clock.nowEpochMs()
        val deadlines = deadlineDao.getAll()

        for ((index, entity) in deadlines.withIndex()) {
            val window = runCatching { DeadlineWindow.valueOf(entity.windowGroup) }.getOrNull() ?: continue
            val targetDate = runCatching { IstDate(entity.targetDateIst) }.getOrNull() ?: continue

            val nextTriggerDate = findNextPingDate(window, todayIst, targetDate) ?: continue
            val triggerAtMs = ZonedDateTime.of(
                nextTriggerDate.toLocalDate(),
                LocalTime.of(9, 0),
                IstDate.IST_ZONE
            ).toInstant().toEpochMilli()

            if (triggerAtMs <= nowMs) continue

            val intent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
                action = DeadlineAlarmReceiver.ACTION_DEADLINE_PING
                putExtra(DeadlineAlarmReceiver.EXTRA_DEADLINE_ID, entity.id)
                putExtra(DeadlineAlarmReceiver.EXTRA_WINDOW_GROUP, entity.windowGroup)
                putExtra(DeadlineAlarmReceiver.EXTRA_TITLE, entity.title)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_BASE + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canExact) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
        }
    }

    private fun findNextPingDate(
        window: DeadlineWindow,
        todayIst: IstDate,
        targetDate: IstDate
    ): IstDate? {
        var cursor = todayIst
        val maxLookahead = 120
        for (i in 0..maxLookahead) {
            val severity = deadlineCalculator.evaluateSeverity(window, cursor)
            if (severity != DeadlineSeverity.NONE && deadlineCalculator.shouldPingOnDate(window, cursor)) {
                return cursor
            }
            if (cursor > targetDate && severity == DeadlineSeverity.NONE) {
                break
            }
            cursor = cursor.plusDays(1)
        }
        return null
    }

    companion object {
        private const val REQUEST_CODE_BASE = 4100
    }
}
