package com.kenji.app.data.repository

import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.dao.CalendarDaySummary
import com.kenji.app.data.local.dao.PenScreenRatioRow
import com.kenji.app.data.local.dao.PillarTotalRow
import com.kenji.app.data.local.dao.SubjectMockTrendRow
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.flow.Flow

class ProgressRepository(
    private val db: KenjiDatabase,
    private val todayRepository: TodayRepository
) {
    fun observePillarTotals(fromDate: IstDate, toDate: IstDate): Flow<List<PillarTotalRow>> =
        db.progressDao().observePillarTotals(fromDate.iso, toDate.iso)

    fun observePenScreenRatio(fromDate: IstDate, toDate: IstDate): Flow<PenScreenRatioRow> =
        db.progressDao().observePenScreenRatio(fromDate.iso, toDate.iso)

    fun observeMockTrends(): Flow<List<SubjectMockTrendRow>> =
        db.progressDao().observeMockTrends()

    fun observeCalendarHeatmap(yearMonthPrefix: String): Flow<List<CalendarDaySummary>> =
        db.progressDao().observeCalendarHeatmap(yearMonthPrefix)

    fun observeDailyTotals(fromDate: IstDate, toDate: IstDate): Flow<List<CalendarDaySummary>> =
        db.progressDao().observeDailyTotals(fromDate.iso, toDate.iso)

    fun observeDaySessions(date: IstDate): Flow<List<com.kenji.app.data.local.entity.StudySessionEntity>> =
        db.studySessionDao().observeByDate(date.iso)

    fun observeDayState(date: IstDate): Flow<com.kenji.app.data.local.entity.DailyStateEntity?> =
        db.dailyStateDao().observeByDate(date.iso)

    fun observeDayAnki(date: IstDate): Flow<List<com.kenji.app.data.local.entity.AnkiDailySnapshotEntity>> =
        db.ankiDailySnapshotDao().observeByDate(date.iso)

    /**
     * Logs a backdated study session from Progress > History and automatically recalculates
     * AnkiGuardrailEngine (Comeback Rule / Brake) from [backdatedDate] forward to todayIst.
     */
    suspend fun logBackdatedSession(
        backdatedDate: IstDate,
        pillar: Pillar,
        subjectId: SubjectId?,
        chapterId: ChapterId?,
        kind: SessionKind,
        durationSec: Int,
        penVerified: Boolean
    ) {
        todayRepository.logStudySession(
            date = backdatedDate,
            pillar = pillar,
            subjectId = subjectId,
            chapterId = chapterId,
            kind = kind,
            durationSec = durationSec,
            penVerified = penVerified
        )
    }

    /**
     * Logs a backdated Anki snapshot from Progress > History and triggers
     * AnkiGuardrailEngine.recalculateFrom(backdatedDate) forward to todayIst.
     */
    suspend fun logBackdatedAnki(
        backdatedDate: IstDate,
        deckName: String,
        durationSec: Int,
        reviewCount: Int
    ) {
        todayRepository.logManualAnki(
            date = backdatedDate,
            deckName = deckName,
            durationSec = durationSec,
            reviewCount = reviewCount
        )
    }
}
