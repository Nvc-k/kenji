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
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.domain.engine.AdaptiveBacklogEngine
import com.kenji.domain.engine.IstWindow
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.TodayBlockKind
import com.kenji.domain.engine.TodayScheduleBlock
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScheduleAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? KenjiApplication ?: return
        val container = app.container

        when (action) {
            ACTION_SCHEDULE_PING -> {
                val blockId = intent.getStringExtra(EXTRA_BLOCK_ID) ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Alarms fire 5 minutes before block.startTimeIst, so a 00:02 block fires at 23:57
                        // the previous evening. Resolve the target IST date by adding the early offset.
                        val targetIst = IstDate.fromEpochMs(
                            container.clock.nowEpochMs() + ScheduleAlarmScheduler.EARLY_OFFSET_MS
                        )
                        val block = container.database.scheduleBlockDao().getById(blockId)
                        if (block != null && shouldNotify(container, block, targetIst)) {
                            postScheduleNotification(context, block)
                        }
                        container.scheduleAlarmScheduler.rescheduleAll()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_QUICK_CONFIRM -> {
                val blockId = intent.getStringExtra(EXTRA_BLOCK_ID) ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val todayIst = container.clock.todayIst()
                        val block = container.database.scheduleBlockDao().getById(blockId)
                        if (block != null) {
                            val pillar = runCatching { Pillar.valueOf(block.pillar) }.getOrDefault(Pillar.OTHER)
                            val kind = runCatching { SessionKind.valueOf(block.defaultKind) }.getOrDefault(SessionKind.CUSTOM)
                            val subjectId = if (pillar == Pillar.CBSE) SubjectId("041") else null
                            val overrideMs = IstDate.epochMsAtIstTime(todayIst, block.startTimeIst)
                            container.todayRepository.logStudySession(
                                date = todayIst,
                                pillar = pillar,
                                subjectId = subjectId,
                                chapterId = null,
                                kind = kind,
                                durationSec = block.targetMin.coerceAtLeast(1) * 60,
                                penVerified = kind.isPenVerified(),
                                modeTag = DayMode.NORMAL,
                                scheduledBlockId = block.id,
                                loggedAtMsOverride = overrideMs
                            )
                            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                            nm?.cancel(ScheduleAlarmScheduler.requestCodeFor(block.id))
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_STREAK_SAVER -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val todayIst = container.clock.todayIst()
                        val eval = container.todayRepository.computeStreakEvaluation(todayIst, 20)
                        if (eval.streakDays > 0 && eval.status == StreakStatus.AT_RISK) {
                            postStreakSaverNotification(context, eval.streakDays)
                        }
                        container.scheduleAlarmScheduler.rescheduleAll()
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
                        container.scheduleAlarmScheduler.rescheduleAll()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private suspend fun shouldNotify(
        container: com.kenji.app.di.AppContainer,
        block: ScheduleBlockEntity,
        todayIst: IstDate
    ): Boolean {
        if (!block.isEnabled || block.deletedAtMs != null) return false
        if (!ScheduleAlarmScheduler.matchesDaysMask(block.daysMask, todayIst)) return false

        val dailyState = container.database.dailyStateDao().getByDate(todayIst.iso)
        if (dailyState?.dayMode == DayMode.REST.name) return false

        val sessions = container.database.studySessionDao().getByDate(todayIst.iso)
        if (sessions.any { it.modeTag == DayMode.REST.name }) return false

        val loggedSec = sessions
            .filter { it.scheduledBlockId == block.id }
            .sumOf { it.durationSec }
        val thresholdSec = (block.targetMin * 60 * 8) / 10
        if (loggedSec >= thresholdSec) return false

        // Suppress redundant ping if unlinked/extra study or 14-day rolling surplus already covers this block
        val pillar = runCatching { Pillar.valueOf(block.pillar) }.getOrDefault(Pillar.OTHER)
        val kind = runCatching { SessionKind.valueOf(block.defaultKind) }.getOrDefault(SessionKind.CUSTOM)
        val window = runCatching { IstWindow.valueOf(block.window) }.getOrDefault(IstWindow.MIDDAY)
        val candidateBlock = TodayScheduleBlock(
            id = block.id,
            kind = TodayBlockKind.MIDDAY_CBSE,
            window = window,
            startTimeIst = block.startTimeIst,
            title = block.title,
            pillar = pillar,
            defaultKind = kind,
            targetSec = block.targetMin.coerceAtLeast(0) * 60,
            loggedSec = loggedSec,
            isCompleted = false
        )
        val extraByPillar = sessions
            .filter { it.scheduledBlockId == null }
            .groupBy { runCatching { Pillar.valueOf(it.pillar) }.getOrDefault(Pillar.OTHER) }
            .mapValues { (_, list) -> list.sumOf { it.durationSec } }
        val rolling14d = container.todayRepository.computeRolling14DayBalance(todayIst)
        val adaptive = AdaptiveBacklogEngine.allocate(
            todayIst = todayIst,
            todayWaitingBlocks = listOf(candidateBlock),
            todayExtraSecByPillar = extraByPillar,
            rollingHistory14d = rolling14d
        )
        return adaptive.remainingWaitingBlocks.isNotEmpty()
    }

    private fun postStreakSaverNotification(context: Context, streakDays: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "today")
        }
        val tapPending = PendingIntent.getActivity(
            context,
            ScheduleAlarmScheduler.REQUEST_CODE_STREAK_SAVER,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, KenjiApplication.CHANNEL_SCHEDULE)
            .setSmallIcon(R.drawable.ic_stat_kenji)
            .setContentTitle("Keep your ${streakDays}d streak alive")
            .setContentText("Even 5m counts — log a quick block before midnight.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(ScheduleAlarmScheduler.REQUEST_CODE_STREAK_SAVER, notification)
    }

    private fun postScheduleNotification(context: Context, block: ScheduleBlockEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notifId = ScheduleAlarmScheduler.requestCodeFor(block.id)
        val (title, body) = copyForBlock(block)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "today")
        }
        val tapPending = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val confirmIntent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = ACTION_QUICK_CONFIRM
            putExtra(EXTRA_BLOCK_ID, block.id)
        }
        val confirmPending = PendingIntent.getBroadcast(
            context,
            notifId + 10_000,
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, KenjiApplication.CHANNEL_SCHEDULE)
            .setSmallIcon(R.drawable.ic_stat_kenji)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .addAction(0, "Confirm ${block.targetMin}m", confirmPending)

        if (block.defaultKind == SessionKind.ANKI.name) {
            val ankiIntent = context.packageManager
                .getLaunchIntentForPackage(AnkiContentProviderReader.ANKI_PACKAGE)
                ?: tapIntent
            val ankiPending = PendingIntent.getActivity(
                context,
                notifId + 20_000,
                ankiIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Open Anki", ankiPending)
        } else {
            val timerIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_START_TAB, "today")
                putExtra(MainActivity.EXTRA_OPEN_TIMER, true)
                putExtra(MainActivity.EXTRA_TIMER_PILLAR, block.pillar)
            }
            val timerPending = PendingIntent.getActivity(
                context,
                notifId + 20_000,
                timerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Start Timer", timerPending)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(notifId, builder.build())
    }

    private fun copyForBlock(block: ScheduleBlockEntity): Pair<String, String> = when (block.id) {
        "sched_morning_anki" -> "Morning Anki in 5m · ${block.startTimeIst}" to
            "Get ready — clear your due cards first."
        "sched_walks_audio" -> "Walks Audio in 5m · ${block.startTimeIst}" to
            "Start setting up — replay audio you already watched."
        "sched_midday_cbse" -> "CBSE Study in 5m · ${block.startTimeIst}" to
            "Get ready and set up for a quick solve session."
        "sched_lunch_reading" -> "Lunch Reading in 5m · ${block.startTimeIst}" to
            "Get ready — listen along, then check new words."
        "sched_evening_pc" -> "Evening Korean in 5m · ${block.startTimeIst}" to
            "Start setting up — watch a video and shadow for 5m."
        "sched_night_anki" -> "Pre-sleep Anki in 5m · ${block.startTimeIst}" to
            "Get ready to wrap up any leftover cards."
        else -> "${block.title} in 5m · ${block.startTimeIst}" to
            "Get ready and start setting up for ${block.title} (${block.targetMin}m)."
    }

    companion object {
        const val ACTION_SCHEDULE_PING = "com.kenji.app.ACTION_SCHEDULE_PING"
        const val ACTION_QUICK_CONFIRM = "com.kenji.app.ACTION_QUICK_CONFIRM"
        const val ACTION_STREAK_SAVER = "com.kenji.app.ACTION_STREAK_SAVER"
        const val EXTRA_BLOCK_ID = "schedule_block_id"
        const val EXTRA_START_TAB = "extra_start_tab"
        const val EXTRA_OPEN_TIMER = "extra_open_timer"
    }
}
