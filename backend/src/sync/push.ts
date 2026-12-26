import type { Context } from 'hono';
import {
  type MutationAck,
  type SyncMutationInput,
  SyncPushRequestSchema,
  computeCanonicalHash,
} from '../contracts/sync';
import type { Env } from '../env';
import { dbRowToPayload, getEntityId } from './mappers';

interface IdempotencyRow {
  client_mutation_id: string;
  request_hash: string;
  status: string;
  response_json: string;
}

function buildUpsertStatement(db: D1Database, m: SyncMutationInput): D1PreparedStatement {
  switch (m.entityType) {
    case 'daily_state': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO daily_state (date, day_mode, tier_snapshot, study_phase_snapshot, notes, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?)
           ON CONFLICT(date) DO UPDATE SET
             day_mode = excluded.day_mode,
             tier_snapshot = excluded.tier_snapshot,
             study_phase_snapshot = excluded.study_phase_snapshot,
             notes = excluded.notes,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(p.date, p.dayMode, p.tierSnapshot, p.studyPhaseSnapshot, p.notes, p.updatedAtMs);
    }
    case 'study_session': {
      const p = m.payload;
      const deletedAtMs = m.op === 'DELETE' ? (p.deletedAtMs ?? p.updatedAtMs) : (p.deletedAtMs ?? null);
      return db
        .prepare(
          `INSERT INTO study_sessions (id, date, pillar, subject_id, chapter_id, mode, duration_sec, pen_verified, logged_at_ms, logged_hour_ist, mode_tag, custom_label, note, scheduled_block_id, log_source, time_variance_min, created_at_ms, updated_at_ms, deleted_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             date = excluded.date,
             pillar = excluded.pillar,
             subject_id = excluded.subject_id,
             chapter_id = excluded.chapter_id,
             mode = excluded.mode,
             duration_sec = excluded.duration_sec,
             pen_verified = excluded.pen_verified,
             logged_at_ms = excluded.logged_at_ms,
             logged_hour_ist = excluded.logged_hour_ist,
             mode_tag = excluded.mode_tag,
             custom_label = excluded.custom_label,
             note = excluded.note,
             scheduled_block_id = excluded.scheduled_block_id,
             log_source = excluded.log_source,
             time_variance_min = excluded.time_variance_min,
             created_at_ms = excluded.created_at_ms,
             updated_at_ms = excluded.updated_at_ms,
             deleted_at_ms = excluded.deleted_at_ms`,
        )
        .bind(
          p.id,
          p.date,
          p.pillar,
          p.subjectId ?? null,
          p.chapterId ?? null,
          p.mode,
          p.durationSec,
          p.penVerified ? 1 : 0,
          p.loggedAtMs ?? 0,
          p.loggedHourIst ?? 0,
          p.modeTag ?? 'NORMAL',
          p.customLabel ?? null,
          p.note ?? '',
          p.scheduledBlockId ?? null,
          p.logSource ?? 'LOG_NOW',
          p.timeVarianceMin ?? 0,
          p.createdAtMs,
          p.updatedAtMs,
          deletedAtMs,
        );
    }
    case 'schedule_block': {
      const p = m.payload;
      const deletedAtMs = m.op === 'DELETE' ? (p.deletedAtMs ?? p.updatedAtMs) : (p.deletedAtMs ?? null);
      return db
        .prepare(
          `INSERT INTO schedule_blocks (id, window, start_time_ist, title, pillar, default_kind, target_min, days_mask, is_enabled, sort_order, updated_at_ms, deleted_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             window = excluded.window,
             start_time_ist = excluded.start_time_ist,
             title = excluded.title,
             pillar = excluded.pillar,
             default_kind = excluded.default_kind,
             target_min = excluded.target_min,
             days_mask = excluded.days_mask,
             is_enabled = excluded.is_enabled,
             sort_order = excluded.sort_order,
             updated_at_ms = excluded.updated_at_ms,
             deleted_at_ms = excluded.deleted_at_ms`,
        )
        .bind(
          p.id,
          p.window,
          p.startTimeIst,
          p.title,
          p.pillar,
          p.defaultKind,
          p.targetMin,
          p.daysMask,
          p.isEnabled ? 1 : 0,
          p.sortOrder,
          p.updatedAtMs,
          deletedAtMs,
        );
    }
    case 'cbse_subject': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO cbse_subjects (id, name, practical_banked, practical_max, theory_max, min_pass_theory, baseline_may_2026, target_theory_min, target_theory_max, practical_carry_verified, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             name = excluded.name,
             practical_banked = excluded.practical_banked,
             practical_max = excluded.practical_max,
             theory_max = excluded.theory_max,
             min_pass_theory = excluded.min_pass_theory,
             baseline_may_2026 = excluded.baseline_may_2026,
             target_theory_min = excluded.target_theory_min,
             target_theory_max = excluded.target_theory_max,
             practical_carry_verified = excluded.practical_carry_verified,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(
          p.id,
          p.name,
          p.practicalBanked,
          p.practicalMax,
          p.theoryMax,
          p.minPassTheory,
          p.baselineMay2026,
          p.targetTheoryMin,
          p.targetTheoryMax,
          p.practicalCarryVerified ? 1 : 0,
          p.updatedAtMs,
        );
    }
    case 'cbse_chapter': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO cbse_chapters (id, subject_id, phase_group, attack_order, title, unit_weight, status, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             subject_id = excluded.subject_id,
             phase_group = excluded.phase_group,
             attack_order = excluded.attack_order,
             title = excluded.title,
             unit_weight = excluded.unit_weight,
             status = excluded.status,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(p.id, p.subjectId, p.phaseGroup, p.attackOrder, p.title, p.unitWeight, p.status, p.updatedAtMs);
    }
    case 'mock_exam': {
      const p = m.payload;
      const deletedAtMs = m.op === 'DELETE' ? (p.deletedAtMs ?? p.updatedAtMs) : (p.deletedAtMs ?? null);
      return db
        .prepare(
          `INSERT INTO mock_exams (id, subject_id, date, duration_sec, score, max_score, paper_ref, updated_at_ms, deleted_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             subject_id = excluded.subject_id,
             date = excluded.date,
             duration_sec = excluded.duration_sec,
             score = excluded.score,
             max_score = excluded.max_score,
             paper_ref = excluded.paper_ref,
             updated_at_ms = excluded.updated_at_ms,
             deleted_at_ms = excluded.deleted_at_ms`,
        )
        .bind(p.id, p.subjectId, p.date, p.durationSec, p.score, p.maxScore, p.paperRef, p.updatedAtMs, deletedAtMs);
    }
    case 'error_entry': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO error_entries (id, subject_id, chapter_id, prompt_ref, mistake_type, note, photo_local_path, created_date_ist, due_resolve_at, status, resolve_attempts, last_resolved_at, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             subject_id = excluded.subject_id,
             chapter_id = excluded.chapter_id,
             prompt_ref = excluded.prompt_ref,
             mistake_type = excluded.mistake_type,
             note = excluded.note,
             photo_local_path = COALESCE(excluded.photo_local_path, error_entries.photo_local_path),
             created_date_ist = excluded.created_date_ist,
             due_resolve_at = excluded.due_resolve_at,
             status = excluded.status,
             resolve_attempts = excluded.resolve_attempts,
             last_resolved_at = excluded.last_resolved_at,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(
          p.id,
          p.subjectId,
          p.chapterId,
          p.promptRef,
          p.mistakeType,
          p.note,
          p.photoLocalPath ?? null,
          p.createdDateIst,
          p.dueResolveAt,
          p.status,
          p.resolveAttempts,
          p.lastResolvedAt ?? null,
          p.updatedAtMs,
        );
    }
    case 'anki_snapshot': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO anki_daily_snapshots (id, date, deck_name, source, baseline_remaining_count, latest_remaining_count, cp_duration_sec, manual_duration_sec, duration_sec, new_count, review_count, correct_count, lapses_count, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(date, deck_name) DO UPDATE SET
             source = CASE WHEN anki_daily_snapshots.source != excluded.source THEN 'MERGED' ELSE excluded.source END,
             baseline_remaining_count = COALESCE(anki_daily_snapshots.baseline_remaining_count, excluded.baseline_remaining_count),
             latest_remaining_count = COALESCE(excluded.latest_remaining_count, anki_daily_snapshots.latest_remaining_count),
             cp_duration_sec = MAX(anki_daily_snapshots.cp_duration_sec, excluded.cp_duration_sec),
             manual_duration_sec = MAX(anki_daily_snapshots.manual_duration_sec, excluded.manual_duration_sec),
             duration_sec = MAX(anki_daily_snapshots.duration_sec, excluded.duration_sec, anki_daily_snapshots.cp_duration_sec, excluded.cp_duration_sec, anki_daily_snapshots.manual_duration_sec, excluded.manual_duration_sec),
             new_count = MAX(anki_daily_snapshots.new_count, excluded.new_count),
             review_count = MAX(anki_daily_snapshots.review_count, excluded.review_count),
             correct_count = MAX(anki_daily_snapshots.correct_count, excluded.correct_count),
             lapses_count = MAX(anki_daily_snapshots.lapses_count, excluded.lapses_count),
             updated_at_ms = MAX(anki_daily_snapshots.updated_at_ms, excluded.updated_at_ms)`,
        )
        .bind(
          p.id,
          p.date,
          p.deckName,
          p.source,
          p.baselineRemainingCount ?? null,
          p.latestRemainingCount ?? null,
          p.cpDurationSec,
          p.manualDurationSec,
          p.durationSec,
          p.newCount,
          p.reviewCount,
          p.correctCount,
          p.lapsesCount,
          p.updatedAtMs,
        );
    }
    case 'lang_config': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO lang_config (id, active_phase, active_tier, total_ko_base_sec, total_jp_base_sec, brake_state, brake_last_evaluated_date, comeback_remaining_days, comeback_last_decremented_date, updated_at_ms)
           VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             active_phase = excluded.active_phase,
             active_tier = excluded.active_tier,
             total_ko_base_sec = excluded.total_ko_base_sec,
             total_jp_base_sec = excluded.total_jp_base_sec,
             brake_state = excluded.brake_state,
             brake_last_evaluated_date = excluded.brake_last_evaluated_date,
             comeback_remaining_days = excluded.comeback_remaining_days,
             comeback_last_decremented_date = excluded.comeback_last_decremented_date,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(
          p.activePhase,
          p.activeTier,
          p.totalKoBaseSec,
          p.totalJpBaseSec,
          p.brakeState,
          p.brakeLastEvaluatedDate ?? null,
          p.comebackRemainingDays,
          p.comebackLastDecrementedDate ?? null,
          p.updatedAtMs,
        );
    }
    case 'lang_block': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO lang_block_completions (id, date, block_key, completed, duration_sec, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?)
           ON CONFLICT(date, block_key) DO UPDATE SET
             completed = excluded.completed,
             duration_sec = excluded.duration_sec,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(p.id, p.date, p.blockKey, p.completed ? 1 : 0, p.durationSec, p.updatedAtMs);
    }
    case 'deadline': {
      const p = m.payload;
      return db
        .prepare(
          `INSERT INTO deadlines (id, window_group, title, target_date_ist, escalation_level, checklist_json, acknowledged_at_ms, updated_at_ms)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(id) DO UPDATE SET
             window_group = excluded.window_group,
             title = excluded.title,
             target_date_ist = excluded.target_date_ist,
             escalation_level = excluded.escalation_level,
             checklist_json = excluded.checklist_json,
             acknowledged_at_ms = excluded.acknowledged_at_ms,
             updated_at_ms = excluded.updated_at_ms`,
        )
        .bind(
          p.id,
          p.windowGroup,
          p.title,
          p.targetDateIst,
          p.escalationLevel,
          p.checklistJson,
          p.acknowledgedAtMs ?? null,
          p.updatedAtMs,
        );
    }
  }
}

async function fetchExistingRow(
  db: D1Database,
  m: SyncMutationInput,
): Promise<Record<string, unknown> | null> {
  switch (m.entityType) {
    case 'daily_state':
      return db.prepare('SELECT * FROM daily_state WHERE date = ?').bind(m.payload.date).first();
    case 'study_session':
      return db.prepare('SELECT * FROM study_sessions WHERE id = ?').bind(m.payload.id).first();
    case 'cbse_subject':
      return db.prepare('SELECT * FROM cbse_subjects WHERE id = ?').bind(m.payload.id).first();
    case 'cbse_chapter':
      return db.prepare('SELECT * FROM cbse_chapters WHERE id = ?').bind(m.payload.id).first();
    case 'mock_exam':
      return db.prepare('SELECT * FROM mock_exams WHERE id = ?').bind(m.payload.id).first();
    case 'error_entry':
      return db.prepare('SELECT * FROM error_entries WHERE id = ?').bind(m.payload.id).first();
    case 'anki_snapshot':
      return db
        .prepare('SELECT * FROM anki_daily_snapshots WHERE id = ? OR (date = ? AND deck_name = ?)')
        .bind(m.payload.id, m.payload.date, m.payload.deckName)
        .first();
    case 'lang_config':
      return db.prepare('SELECT * FROM lang_config WHERE id = 1').first();
    case 'lang_block':
      return db
        .prepare('SELECT * FROM lang_block_completions WHERE id = ? OR (date = ? AND block_key = ?)')
        .bind(m.payload.id, m.payload.date, m.payload.blockKey)
        .first();
    case 'deadline':
      return db.prepare('SELECT * FROM deadlines WHERE id = ?').bind(m.payload.id).first();
    case 'schedule_block':
      return db.prepare('SELECT * FROM schedule_blocks WHERE id = ?').bind(m.payload.id).first();
  }
}

async function processSingleMutation(
  db: D1Database,
  m: SyncMutationInput,
): Promise<MutationAck> {
  const requestHash = await computeCanonicalHash({
    entityType: m.entityType,
    op: m.op,
    payload: m.payload,
  });

  const existingIdempotency = await db
    .prepare('SELECT client_mutation_id, request_hash, status, response_json FROM sync_idempotency WHERE client_mutation_id = ?')
    .bind(m.clientMutationId)
    .first<IdempotencyRow>();

  if (existingIdempotency) {
    if (existingIdempotency.request_hash !== requestHash) {
      return {
        clientMutationId: m.clientMutationId,
        status: 'TERMINAL_ERROR',
        errorCode: 'IDEMPOTENCY_KEY_REUSED',
        errorMessage: 'clientMutationId already exists with a different payload hash',
      };
    }
    const cached = JSON.parse(existingIdempotency.response_json) as MutationAck;
    return {
      ...cached,
      status: 'ALREADY_APPLIED',
    };
  }

  const existingRow = await fetchExistingRow(db, m);
  const nowMs = Date.now();
  const entityId = getEntityId(m);

  // Conflict detection per entity policy
  let serverWins = false;
  let resolution = 'SERVER_WINS';

  if (existingRow) {
    if (m.entityType === 'error_entry') {
      const serverAttempts = Number(existingRow.resolve_attempts);
      const clientAttempts = m.payload.resolveAttempts;
      const serverUpdated = Number(existingRow.updated_at_ms);
      if (
        serverAttempts > clientAttempts ||
        (serverAttempts === clientAttempts && serverUpdated > m.payload.updatedAtMs)
      ) {
        serverWins = true;
        resolution = 'ERROR_HIGHER_ATTEMPTS_WINS';
      }
    } else if (m.entityType === 'anki_snapshot') {
      // Field-level max() merge always applies cleanly without dropping either side
      serverWins = false;
    } else {
      const serverUpdated = Number(existingRow.updated_at_ms);
      if (serverUpdated > m.baseUpdatedAtMs && serverUpdated > m.payload.updatedAtMs) {
        serverWins = true;
        resolution = 'SERVER_NEWER_WINS';
      }
    }
  }

  if (serverWins && existingRow) {
    const serverPayloadJson = JSON.stringify(dbRowToPayload(m.entityType, existingRow));
    const ack: MutationAck = {
      clientMutationId: m.clientMutationId,
      status: 'CONFLICT_LOGGED',
      serverRecordJson: serverPayloadJson,
    };
    const conflictId = crypto.randomUUID();
    const conflictStmt = db
      .prepare(
        `INSERT INTO sync_conflicts (id, client_mutation_id, entity_type, entity_id, resolution, local_payload_json, server_payload_json, occurred_at_ms)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      )
      .bind(
        conflictId,
        m.clientMutationId,
        m.entityType,
        entityId,
        resolution,
        JSON.stringify(m.payload),
        serverPayloadJson,
        nowMs,
      );
    const idempotencyStmt = db
      .prepare(
        `INSERT INTO sync_idempotency (client_mutation_id, request_hash, status, response_json, created_at_ms)
         VALUES (?, ?, ?, ?, ?)`,
      )
      .bind(m.clientMutationId, requestHash, 'CONFLICT_LOGGED', JSON.stringify(ack), nowMs);

    await db.batch([conflictStmt, idempotencyStmt]);
    return ack;
  }

  // Apply mutation + claim idempotency atomically in env.DB.batch([...])
  const ack: MutationAck = {
    clientMutationId: m.clientMutationId,
    status: 'APPLIED',
  };
  const domainStmt = buildUpsertStatement(db, m);
  const idempotencyStmt = db
    .prepare(
      `INSERT INTO sync_idempotency (client_mutation_id, request_hash, status, response_json, created_at_ms)
       VALUES (?, ?, ?, ?, ?)`,
    )
    .bind(m.clientMutationId, requestHash, 'APPLIED', JSON.stringify(ack), nowMs);

  await db.batch([domainStmt, idempotencyStmt]);
  return ack;
}

export async function handleSyncPush(c: Context<{ Bindings: Env }>): Promise<Response> {
  let body: unknown;
  try {
    body = await c.req.json();
  } catch {
    return c.json(
      { error: { code: 'INVALID_JSON', message: 'Request body must be valid JSON' } },
      400,
    );
  }

  const parsed = SyncPushRequestSchema.safeParse(body);
  if (!parsed.success) {
    return c.json(
      {
        error: {
          code: 'VALIDATION_ERROR',
          message: 'Invalid sync push payload',
          details: parsed.error.flatten(),
        },
      },
      400,
    );
  }

  const results: MutationAck[] = [];
  for (const mutation of parsed.data.mutations) {
    const ack = await processSingleMutation(c.env.DB, mutation);
    results.push(ack);
  }

  if (results.some((r) => r.errorCode === 'IDEMPOTENCY_KEY_REUSED')) {
    return c.json(
      {
        error: {
          code: 'IDEMPOTENCY_KEY_REUSED',
          message: 'One or more clientMutationIds were reused with a different payload',
        },
        results,
      },
      422,
    );
  }

  return c.json({ results }, 200);
}
