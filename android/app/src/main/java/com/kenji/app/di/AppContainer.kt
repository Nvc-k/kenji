package com.kenji.app.di

import android.content.Context
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.remote.GitHubUpdater
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.app.data.repository.AnkiGuardrailCoordinator
import com.kenji.app.data.repository.ErrorRepository
import com.kenji.app.data.repository.OutboxEnqueuer
import com.kenji.app.data.repository.ProgressRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.data.repository.TodayRepository
import com.kenji.app.data.sync.RoomSyncStore
import com.kenji.app.data.sync.SyncEngine
import com.kenji.app.platform.ColorOsHealthChecker
import com.kenji.app.platform.DeadlineAlarmScheduler
import com.kenji.app.platform.ErrorPhotoStorage
import com.kenji.app.platform.ScheduleAlarmScheduler
import com.kenji.domain.engine.AnkiGuardrailEngine
import com.kenji.domain.engine.DeadlineCalculator
import com.kenji.domain.engine.ErrorResolveQueue
import com.kenji.domain.engine.PenOverScreenCalculator
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.SystemIstClock

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: IstClock by lazy { SystemIstClock() }

    val database: KenjiDatabase by lazy {
        KenjiDatabase.create(appContext, clock)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val ankiReader: AnkiContentProviderReader by lazy {
        AnkiContentProviderReader(appContext)
    }

    val apiClient: KenjiApiClient by lazy {
        KenjiApiClient()
    }

    val gitHubUpdater: GitHubUpdater by lazy {
        GitHubUpdater(appContext)
    }

    val colorOsHealthChecker: ColorOsHealthChecker by lazy {
        ColorOsHealthChecker(appContext, ankiReader)
    }

    val errorPhotoStorage: ErrorPhotoStorage by lazy {
        ErrorPhotoStorage(appContext)
    }

    val deadlineCalculator: DeadlineCalculator by lazy {
        DeadlineCalculator()
    }

    val penOverScreenCalculator: PenOverScreenCalculator by lazy {
        PenOverScreenCalculator()
    }

    val ankiGuardrailEngine: AnkiGuardrailEngine by lazy {
        AnkiGuardrailEngine()
    }

    val errorResolveQueue: ErrorResolveQueue by lazy {
        ErrorResolveQueue()
    }

    private val outboxEnqueuer: OutboxEnqueuer by lazy {
        OutboxEnqueuer(database.syncOutboxDao())
    }

    val guardrailCoordinator: AnkiGuardrailCoordinator by lazy {
        AnkiGuardrailCoordinator(
            dailyStateDao = database.dailyStateDao(),
            ankiDao = database.ankiDailySnapshotDao(),
            sessionDao = database.studySessionDao(),
            langConfigDao = database.langConfigDao(),
            outboxEnqueuer = outboxEnqueuer,
            engine = ankiGuardrailEngine
        )
    }

    val todayRepository: TodayRepository by lazy {
        TodayRepository(
            db = database,
            settingsDataStore = settingsDataStore,
            ankiReader = ankiReader,
            guardrailCoordinator = guardrailCoordinator,
            outboxEnqueuer = outboxEnqueuer,
            clock = clock,
            onScheduleChanged = { scheduleAlarmScheduler.rescheduleAll() }
        )
    }

    val studyRepository: StudyRepository by lazy {
        StudyRepository(
            db = database,
            outboxEnqueuer = outboxEnqueuer,
            clock = clock
        )
    }

    val errorRepository: ErrorRepository by lazy {
        ErrorRepository(
            db = database,
            outboxEnqueuer = outboxEnqueuer,
            clock = clock,
            resolveQueue = errorResolveQueue
        )
    }

    val progressRepository: ProgressRepository by lazy {
        ProgressRepository(
            db = database,
            todayRepository = todayRepository
        )
    }

    val syncEngine: SyncEngine by lazy {
        SyncEngine(
            api = apiClient,
            store = RoomSyncStore(database, settingsDataStore),
            clock = clock
        )
    }

    val deadlineAlarmScheduler: DeadlineAlarmScheduler by lazy {
        DeadlineAlarmScheduler(
            context = appContext,
            deadlineDao = database.deadlineDao(),
            deadlineCalculator = deadlineCalculator,
            clock = clock
        )
    }

    val scheduleAlarmScheduler: ScheduleAlarmScheduler by lazy {
        ScheduleAlarmScheduler(
            context = appContext,
            scheduleBlockDao = database.scheduleBlockDao(),
            clock = clock
        )
    }
}
