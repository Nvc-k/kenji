import type { SyncMutationInput } from '../contracts/sync';

export type EntityType = SyncMutationInput['entityType'];

export interface TableSpec {
  tableName: string;
  entityType: EntityType;
  idColumn: string;
}

export const ALL_ENTITY_TABLES: readonly TableSpec[] = [
  { tableName: 'daily_state', entityType: 'daily_state', idColumn: 'date' },
  { tableName: 'study_sessions', entityType: 'study_session', idColumn: 'id' },
  { tableName: 'cbse_subjects', entityType: 'cbse_subject', idColumn: 'id' },
  { tableName: 'cbse_chapters', entityType: 'cbse_chapter', idColumn: 'id' },
  { tableName: 'mock_exams', entityType: 'mock_exam', idColumn: 'id' },
  { tableName: 'error_entries', entityType: 'error_entry', idColumn: 'id' },
  { tableName: 'anki_daily_snapshots', entityType: 'anki_snapshot', idColumn: 'id' },
  { tableName: 'lang_config', entityType: 'lang_config', idColumn: 'id' },
  { tableName: 'lang_block_completions', entityType: 'lang_block', idColumn: 'id' },
  { tableName: 'deadlines', entityType: 'deadline', idColumn: 'id' },
  { tableName: 'schedule_blocks', entityType: 'schedule_block', idColumn: 'id' },
] as const;

export function getEntityId(mutation: SyncMutationInput): string {
  switch (mutation.entityType) {
    case 'daily_state':
      return mutation.payload.date;
    case 'lang_config':
      return String(mutation.payload.id);
    default:
      return mutation.payload.id;
  }
}

export function dbRowToPayload(entityType: EntityType, row: Record<string, unknown>): Record<string, unknown> {
  switch (entityType) {
    case 'daily_state':
      return {
        date: row.date,
        dayMode: row.day_mode,
        tierSnapshot: row.tier_snapshot,
        studyPhaseSnapshot: row.study_phase_snapshot,
        notes: row.notes ?? '',
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'study_session':
      return {
        id: row.id,
        date: row.date,
        pillar: row.pillar,
        subjectId: row.subject_id ?? null,
        chapterId: row.chapter_id ?? null,
        mode: row.mode,
        durationSec: Number(row.duration_sec),
        penVerified: Boolean(row.pen_verified),
        loggedAtMs: Number(row.logged_at_ms ?? 0),
        loggedHourIst: Number(row.logged_hour_ist ?? 0),
        modeTag: row.mode_tag ?? 'NORMAL',
        customLabel: row.custom_label ?? null,
        note: row.note ?? '',
        scheduledBlockId: row.scheduled_block_id ?? null,
        logSource: row.log_source ?? 'LOG_NOW',
        timeVarianceMin: Number(row.time_variance_min ?? 0),
        createdAtMs: Number(row.created_at_ms),
        updatedAtMs: Number(row.updated_at_ms),
        deletedAtMs: row.deleted_at_ms !== null && row.deleted_at_ms !== undefined ? Number(row.deleted_at_ms) : null,
      };
    case 'schedule_block':
      return {
        id: row.id,
        window: row.window,
        startTimeIst: row.start_time_ist,
        title: row.title,
        pillar: row.pillar,
        defaultKind: row.default_kind,
        targetMin: Number(row.target_min),
        daysMask: row.days_mask,
        isEnabled: Boolean(row.is_enabled),
        sortOrder: Number(row.sort_order),
        updatedAtMs: Number(row.updated_at_ms),
        deletedAtMs: row.deleted_at_ms !== null && row.deleted_at_ms !== undefined ? Number(row.deleted_at_ms) : null,
      };
    case 'cbse_subject':
      return {
        id: row.id,
        name: row.name,
        practicalBanked: Number(row.practical_banked),
        practicalMax: Number(row.practical_max),
        theoryMax: Number(row.theory_max),
        minPassTheory: Number(row.min_pass_theory),
        baselineMay2026: Number(row.baseline_may_2026),
        targetTheoryMin: Number(row.target_theory_min),
        targetTheoryMax: Number(row.target_theory_max),
        practicalCarryVerified: Boolean(row.practical_carry_verified),
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'cbse_chapter':
      return {
        id: row.id,
        subjectId: row.subject_id,
        phaseGroup: row.phase_group,
        attackOrder: Number(row.attack_order),
        title: row.title,
        unitWeight: Number(row.unit_weight),
        status: row.status,
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'mock_exam':
      return {
        id: row.id,
        subjectId: row.subject_id,
        date: row.date,
        durationSec: Number(row.duration_sec),
        score: Number(row.score),
        maxScore: Number(row.max_score),
        paperRef: row.paper_ref,
        updatedAtMs: Number(row.updated_at_ms),
        deletedAtMs: row.deleted_at_ms !== null && row.deleted_at_ms !== undefined ? Number(row.deleted_at_ms) : null,
      };
    case 'error_entry':
      return {
        id: row.id,
        subjectId: row.subject_id,
        chapterId: row.chapter_id,
        promptRef: row.prompt_ref,
        mistakeType: row.mistake_type,
        note: row.note ?? '',
        photoLocalPath: row.photo_local_path ?? null,
        createdDateIst: row.created_date_ist,
        dueResolveAt: row.due_resolve_at,
        status: row.status,
        resolveAttempts: Number(row.resolve_attempts),
        lastResolvedAt: row.last_resolved_at ?? null,
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'anki_snapshot':
      return {
        id: row.id,
        date: row.date,
        deckName: row.deck_name,
        source: row.source,
        baselineRemainingCount:
          row.baseline_remaining_count !== null && row.baseline_remaining_count !== undefined
            ? Number(row.baseline_remaining_count)
            : null,
        latestRemainingCount:
          row.latest_remaining_count !== null && row.latest_remaining_count !== undefined
            ? Number(row.latest_remaining_count)
            : null,
        cpDurationSec: Number(row.cp_duration_sec),
        manualDurationSec: Number(row.manual_duration_sec),
        durationSec: Number(row.duration_sec),
        newCount: Number(row.new_count),
        reviewCount: Number(row.review_count),
        correctCount: Number(row.correct_count),
        lapsesCount: Number(row.lapses_count),
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'lang_config':
      return {
        id: Number(row.id),
        activePhase: row.active_phase,
        activeTier: row.active_tier,
        totalKoBaseSec: Number(row.total_ko_base_sec),
        totalJpBaseSec: Number(row.total_jp_base_sec),
        brakeState: row.brake_state,
        brakeLastEvaluatedDate: row.brake_last_evaluated_date ?? null,
        comebackRemainingDays: Number(row.comeback_remaining_days),
        comebackLastDecrementedDate: row.comeback_last_decremented_date ?? null,
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'lang_block':
      return {
        id: row.id,
        date: row.date,
        blockKey: row.block_key,
        completed: Boolean(row.completed),
        durationSec: Number(row.duration_sec),
        updatedAtMs: Number(row.updated_at_ms),
      };
    case 'deadline':
      return {
        id: row.id,
        windowGroup: row.window_group,
        title: row.title,
        targetDateIst: row.target_date_ist,
        escalationLevel: row.escalation_level,
        checklistJson: row.checklist_json,
        acknowledgedAtMs:
          row.acknowledged_at_ms !== null && row.acknowledged_at_ms !== undefined
            ? Number(row.acknowledged_at_ms)
            : null,
        updatedAtMs: Number(row.updated_at_ms),
      };
  }
}
