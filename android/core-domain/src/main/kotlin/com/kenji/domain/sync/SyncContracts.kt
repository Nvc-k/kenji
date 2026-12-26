package com.kenji.domain.sync

import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.ErrorStatus
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@Serializable
enum class SyncOp {
    UPSERT,
    DELETE
}

@Serializable
data class DailyStatePayload(
    val date: IstDate,
    val dayMode: DayMode,
    val tierSnapshot: ScheduleTier,
    val studyPhaseSnapshot: StudyPhase,
    val notes: String = "",
    val updatedAtMs: Long
)

@Serializable
data class StudySessionPayload(
    val id: String,
    val date: IstDate,
    val pillar: Pillar,
    val subjectId: String? = null,
    val chapterId: String? = null,
    val mode: SessionKind,
    val durationSec: Int,
    val penVerified: Boolean,
    val loggedAtMs: Long = 0L,
    val loggedHourIst: Int = 0,
    val modeTag: DayMode = DayMode.NORMAL,
    val customLabel: String? = null,
    val note: String = "",
    val scheduledBlockId: String? = null,
    val logSource: LogSource = LogSource.LOG_NOW,
    val timeVarianceMin: Int = 0,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@Serializable
data class ScheduleBlockPayload(
    val id: String,
    val window: String,
    val startTimeIst: String,
    val title: String,
    val pillar: Pillar,
    val defaultKind: SessionKind,
    val targetMin: Int,
    val daysMask: String,
    val isEnabled: Boolean,
    val sortOrder: Int,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@Serializable
data class CbseSubjectPayload(
    val id: String,
    val name: String,
    val practicalBanked: Int,
    val practicalMax: Int,
    val theoryMax: Int,
    val minPassTheory: Int,
    val baselineMay2026: Int,
    val targetTheoryMin: Int,
    val targetTheoryMax: Int,
    val practicalCarryVerified: Boolean,
    val updatedAtMs: Long
)

@Serializable
data class CbseChapterPayload(
    val id: String,
    val subjectId: String,
    val phaseGroup: ChapterPhaseGroup,
    val attackOrder: Int,
    val title: String,
    val unitWeight: Int,
    val status: ChapterStatus,
    val updatedAtMs: Long
)

@Serializable
data class MockExamPayload(
    val id: String,
    val subjectId: String,
    val date: IstDate,
    val durationSec: Int,
    val score: Double,
    val maxScore: Double,
    val paperRef: String,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@Serializable
data class ErrorEntryPayload(
    val id: String,
    val subjectId: String,
    val chapterId: String,
    val promptRef: String,
    val mistakeType: MistakeType,
    val note: String = "",
    val photoLocalPath: String? = null,
    val createdDateIst: IstDate,
    val dueResolveAt: IstDate,
    val status: ErrorStatus,
    val resolveAttempts: Int,
    val lastResolvedAt: IstDate? = null,
    val updatedAtMs: Long
)

@Serializable
data class AnkiSnapshotPayload(
    val id: String,
    val date: IstDate,
    val deckName: String,
    val source: String,
    val baselineRemainingCount: Int? = null,
    val latestRemainingCount: Int? = null,
    val cpDurationSec: Int,
    val manualDurationSec: Int,
    val durationSec: Int,
    val newCount: Int,
    val reviewCount: Int,
    val correctCount: Int,
    val lapsesCount: Int,
    val updatedAtMs: Long
)

@Serializable
data class LangConfigPayload(
    val id: Int = 1,
    val activePhase: LanguagePhase,
    val activeTier: ScheduleTier,
    val totalKoBaseSec: Long,
    val totalJpBaseSec: Long,
    val brakeState: AnkiBrakeState,
    val brakeLastEvaluatedDate: IstDate? = null,
    val comebackRemainingDays: Int,
    val comebackLastDecrementedDate: IstDate? = null,
    val updatedAtMs: Long
)

@Serializable
data class LangBlockPayload(
    val id: String,
    val date: IstDate,
    val blockKey: String,
    val completed: Boolean,
    val durationSec: Int,
    val updatedAtMs: Long
)

@Serializable
data class DeadlinePayload(
    val id: String,
    val windowGroup: DeadlineWindow,
    val title: String,
    val targetDateIst: IstDate,
    val escalationLevel: DeadlineSeverity,
    val checklistJson: String,
    val acknowledgedAtMs: Long? = null,
    val updatedAtMs: Long
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("entityType")
sealed interface SyncMutationInput {
    val clientMutationId: String
    val op: SyncOp
    val baseUpdatedAtMs: Long

    @Serializable
    @SerialName("daily_state")
    data class DailyStateMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: DailyStatePayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("study_session")
    data class StudySessionMutation(
        override val clientMutationId: String,
        override val op: SyncOp,
        override val baseUpdatedAtMs: Long,
        val payload: StudySessionPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("cbse_subject")
    data class CbseSubjectMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: CbseSubjectPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("cbse_chapter")
    data class CbseChapterMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: CbseChapterPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("mock_exam")
    data class MockExamMutation(
        override val clientMutationId: String,
        override val op: SyncOp,
        override val baseUpdatedAtMs: Long,
        val payload: MockExamPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("error_entry")
    data class ErrorEntryMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: ErrorEntryPayload
    ) : SyncMutationInput {
        init {
            require(op == SyncOp.UPSERT) { "error_entry supports UPSERT only (no DELETE)" }
        }
    }

    @Serializable
    @SerialName("anki_snapshot")
    data class AnkiSnapshotMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: AnkiSnapshotPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("lang_config")
    data class LangConfigMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: LangConfigPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("lang_block")
    data class LangBlockMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: LangBlockPayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("deadline")
    data class DeadlineMutation(
        override val clientMutationId: String,
        override val op: SyncOp = SyncOp.UPSERT,
        override val baseUpdatedAtMs: Long,
        val payload: DeadlinePayload
    ) : SyncMutationInput

    @Serializable
    @SerialName("schedule_block")
    data class ScheduleBlockMutation(
        override val clientMutationId: String,
        override val op: SyncOp,
        override val baseUpdatedAtMs: Long,
        val payload: ScheduleBlockPayload
    ) : SyncMutationInput
}

@Serializable
data class SyncPushRequest(
    val mutations: List<SyncMutationInput>
)

@Serializable
enum class MutationAckStatus {
    APPLIED,
    ALREADY_APPLIED,
    CONFLICT_LOGGED,
    RETRYABLE_ERROR,
    TERMINAL_ERROR
}

@Serializable
data class MutationAck(
    val clientMutationId: String,
    val status: MutationAckStatus,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val serverRecordJson: String? = null
)

@Serializable
data class SyncPushResponse(
    val results: List<MutationAck>
)

@Serializable
data class SyncRecord(
    val entityType: String,
    val entityId: String,
    val updatedAtMs: Long,
    val payloadJson: String
)

@Serializable
data class SyncPullResponse(
    val changes: List<SyncRecord>,
    val nextCursor: Long,
    val hasMore: Boolean
)

@Serializable
data class SyncConflictDto(
    val id: String,
    val clientMutationId: String,
    val entityType: String,
    val entityId: String,
    val resolution: String,
    val localPayloadJson: String,
    val serverPayloadJson: String,
    val occurredAtMs: Long
)
