package com.kenji.app.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kenji.app.data.local.dao.ScheduleBlockDao
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import java.time.LocalTime
import java.time.ZonedDateTime

class ScheduleAlarmScheduler(
    private val context: Context,
    private val scheduleBlockDao: ScheduleBlockDao,
    private val clock: IstClock
) {
    suspend fun rescheduleAll() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val todayIst = clock.todayIst()
        val nowMs = clock.nowEpochMs()
        val blocks = scheduleBlockDao.getAll()

        for (block in blocks) {
            val requestCode = requestCodeFor(block.id)
            val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
                action = ScheduleAlarmReceiver.ACTION_SCHEDULE_PING
                putExtra(ScheduleAlarmReceiver.EXTRA_BLOCK_ID, block.id)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (!block.isEnabled || block.deletedAtMs != null) {
                alarmManager.cancel(pendingIntent)
                continue
            }

            val triggerAtMs = nextTriggerMs(block, todayIst, nowMs) ?: continue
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

        scheduleStreakSaver(alarmManager, todayIst, nowMs)
    }

    private fun scheduleStreakSaver(
        alarmManager: AlarmManager,
        todayIst: IstDate,
        nowMs: Long
    ) {
        val streakTime = LocalTime.of(20, 0)
        val todayAt20 = ZonedDateTime.of(todayIst.toLocalDate(), streakTime, IstDate.IST_ZONE)
            .toInstant()
            .toEpochMilli()
        val triggerAtMs = if (todayAt20 > nowMs) {
            todayAt20
        } else {
            ZonedDateTime.of(todayIst.plusDays(1).toLocalDate(), streakTime, IstDate.IST_ZONE)
                .toInstant()
                .toEpochMilli()
        }

        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ScheduleAlarmReceiver.ACTION_STREAK_SAVER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_STREAK_SAVER,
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
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    private fun nextTriggerMs(
        block: ScheduleBlockEntity,
        todayIst: IstDate,
        nowMs: Long
    ): Long? = computeNextTriggerMs(
        startTimeIst = block.startTimeIst,
        daysMask = block.daysMask,
        todayIst = todayIst,
        nowMs = nowMs
    )

    companion object {
        private const val REQUEST_CODE_BASE = 5200
        const val REQUEST_CODE_STREAK_SAVER = 5999
        const val EARLY_OFFSET_MINUTES = 5L
        const val EARLY_OFFSET_MS = EARLY_OFFSET_MINUTES * 60_000L

        fun requestCodeFor(blockId: String): Int =
            REQUEST_CODE_BASE + (blockId.hashCode() and 0x0FFF)

        internal fun computeNextTriggerMs(
            startTimeIst: String,
            daysMask: String,
            todayIst: IstDate,
            nowMs: Long,
            earlyOffsetMs: Long = EARLY_OFFSET_MS
        ): Long? {
            val parts = startTimeIst.trim().split(":")
            if (parts.size != 2) return null
            val hour = parts[0].toIntOrNull() ?: return null
            val minute = parts[1].toIntOrNull() ?: return null
            val time = runCatching { LocalTime.of(hour, minute) }.getOrNull() ?: return null

            for (dayOffset in 0..7) {
                val candidateDate = todayIst.plusDays(dayOffset.toLong())
                if (!matchesDaysMask(daysMask, candidateDate)) continue
                val blockStartMs = ZonedDateTime.of(candidateDate.toLocalDate(), time, IstDate.IST_ZONE)
                    .toInstant()
                    .toEpochMilli()
                val triggerMs = blockStartMs - earlyOffsetMs
                if (triggerMs > nowMs) {
                    return triggerMs
                }
            }
            return null
        }

        internal fun matchesDaysMask(daysMask: String, dateIst: IstDate): Boolean =
            when (daysMask.uppercase()) {
                "WEEKEND" -> dateIst.isWeekend()
                "WEEKDAY" -> !dateIst.isWeekend()
                else -> true
            }
    }
}
