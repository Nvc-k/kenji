import { describe, expect, it } from 'vitest';
import app from '../src/index';
import { createTestEnv } from './mockD1';

const AUTH_HEADERS = {
  Authorization: 'Bearer test-secret-token-12345',
  'Content-Type': 'application/json',
};

describe('Auth & Health', () => {
  it('allows /v1/health without auth and reports dbOk=true', async () => {
    const { env } = createTestEnv();
    const res = await app.request('/v1/health', { method: 'GET' }, env);
    expect(res.status).toBe(200);
    const body = (await res.json()) as { ok: boolean; dbOk: boolean; version: string };
    expect(body.ok).toBe(true);
    expect(body.dbOk).toBe(true);
    expect(body.version).toBe('2.0.0');
  });

  it('rejects protected routes with missing or invalid Bearer token', async () => {
    const { env } = createTestEnv();
    const r1 = await app.request('/v1/sync/pull', { method: 'GET' }, env);
    expect(r1.status).toBe(401);

    const r2 = await app.request(
      '/v1/sync/pull',
      { method: 'GET', headers: { Authorization: 'Bearer wrong-token' } },
      env,
    );
    expect(r2.status).toBe(401);
  });
});

describe('Sync Push & Pull', () => {
  it('applies a mutation once and replays ALREADY_APPLIED on identical retry', async () => {
    const { env } = createTestEnv();
    const mutationId = '11111111-1111-4111-8111-111111111111';
    const payload = {
      mutations: [
        {
          clientMutationId: mutationId,
          entityType: 'daily_state',
          op: 'UPSERT',
          baseUpdatedAtMs: 0,
          payload: {
            date: '2027-01-18',
            dayMode: 'NORMAL',
            tierSnapshot: 'TIER_2_PRE_JOB',
            studyPhaseSnapshot: 'BASE_MATH_A',
            notes: 'Focused on matrices',
            updatedAtMs: 1000,
          },
        },
      ],
    };

    const r1 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: AUTH_HEADERS, body: JSON.stringify(payload) },
      env,
    );
    expect(r1.status).toBe(200);
    const b1 = (await r1.json()) as { results: Array<{ status: string }> };
    expect(b1.results[0].status).toBe('APPLIED');

    // Retry with different key order in payload -> canonical hash must still match!
    const reorderedPayload = {
      mutations: [
        {
          op: 'UPSERT',
          entityType: 'daily_state',
          clientMutationId: mutationId,
          baseUpdatedAtMs: 0,
          payload: {
            updatedAtMs: 1000,
            notes: 'Focused on matrices',
            studyPhaseSnapshot: 'BASE_MATH_A',
            tierSnapshot: 'TIER_2_PRE_JOB',
            dayMode: 'NORMAL',
            date: '2027-01-18',
          },
        },
      ],
    };

    const r2 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: AUTH_HEADERS, body: JSON.stringify(reorderedPayload) },
      env,
    );
    expect(r2.status).toBe(200);
    const b2 = (await r2.json()) as { results: Array<{ status: string }> };
    expect(b2.results[0].status).toBe('ALREADY_APPLIED');
  });

  it('returns 422 IDEMPOTENCY_KEY_REUSED when clientMutationId is reused with different payload', async () => {
    const { env } = createTestEnv();
    const mutationId = '22222222-2222-4222-8222-222222222222';

    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: mutationId,
              entityType: 'daily_state',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                date: '2027-01-18',
                dayMode: 'NORMAL',
                tierSnapshot: 'TIER_2_PRE_JOB',
                studyPhaseSnapshot: 'BASE_MATH_A',
                notes: 'first',
                updatedAtMs: 1000,
              },
            },
          ],
        }),
      },
      env,
    );

    const r2 = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: mutationId,
              entityType: 'daily_state',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                date: '2027-01-18',
                dayMode: 'CRUNCH',
                tierSnapshot: 'TIER_2_PRE_JOB',
                studyPhaseSnapshot: 'BASE_MATH_A',
                notes: 'tampered',
                updatedAtMs: 1000,
              },
            },
          ],
        }),
      },
      env,
    );

    expect(r2.status).toBe(422);
    const body = (await r2.json()) as {
      error: { code: string };
      results: Array<{ status: string; errorCode: string }>;
    };
    expect(body.error.code).toBe('IDEMPOTENCY_KEY_REUSED');
    expect(body.results[0].status).toBe('TERMINAL_ERROR');
    expect(body.results[0].errorCode).toBe('IDEMPOTENCY_KEY_REUSED');
  });

  it('resolves error_entries conflicts by higher resolve_attempts and logs to sync_conflicts', async () => {
    const { db, env } = createTestEnv();

    // Server receives error_entry with resolveAttempts = 2
    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '33333333-3333-4333-8333-333333333331',
              entityType: 'error_entry',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'err-1',
                subjectId: '041',
                chapterId: 'ch-det',
                promptRef: 'NCERT Ex 4.2 Q11',
                mistakeType: 'CALCULATION',
                note: 'Sign flip',
                createdDateIst: '2027-01-15',
                dueResolveAt: '2027-01-21',
                status: 'MASTERED',
                resolveAttempts: 2,
                lastResolvedAt: '2027-01-18',
                updatedAtMs: 2000,
              },
            },
          ],
        }),
      },
      env,
    );

    // Stale client pushes resolveAttempts = 1 with newer timestamp -> server (attempts=2) MUST win!
    const rConflict = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '33333333-3333-4333-8333-333333333332',
              entityType: 'error_entry',
              op: 'UPSERT',
              baseUpdatedAtMs: 1000,
              payload: {
                id: 'err-1',
                subjectId: '041',
                chapterId: 'ch-det',
                promptRef: 'NCERT Ex 4.2 Q11',
                mistakeType: 'CALCULATION',
                note: 'Older attempt',
                createdDateIst: '2027-01-15',
                dueResolveAt: '2027-01-18',
                status: 'PENDING_RESOLVE',
                resolveAttempts: 1,
                lastResolvedAt: null,
                updatedAtMs: 3000,
              },
            },
          ],
        }),
      },
      env,
    );

    expect(rConflict.status).toBe(200);
    const body = (await rConflict.json()) as {
      results: Array<{ status: string; serverRecordJson?: string }>;
    };
    expect(body.results[0].status).toBe('CONFLICT_LOGGED');
    expect(JSON.parse(body.results[0].serverRecordJson!).resolveAttempts).toBe(2);

    const conflictRow = await db
      .prepare('SELECT resolution, entity_id FROM sync_conflicts WHERE entity_id = ?')
      .bind('err-1')
      .first<{ resolution: string; entity_id: string }>();
    expect(conflictRow?.resolution).toBe('ERROR_HIGHER_ATTEMPTS_WINS');
  });

  it('merges anki_daily_snapshots using max() without losing desktop or mobile progress', async () => {
    const { db, env } = createTestEnv();

    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '44444444-4444-4444-8444-444444444441',
              entityType: 'anki_snapshot',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'anki-2027-01-18-ko',
                date: '2027-01-18',
                deckName: 'Korean_Core',
                source: 'MANUAL',
                baselineRemainingCount: 40,
                latestRemainingCount: 25,
                cpDurationSec: 0,
                manualDurationSec: 900,
                durationSec: 900,
                newCount: 10,
                reviewCount: 30,
                correctCount: 27,
                lapsesCount: 2,
                updatedAtMs: 1000,
              },
            },
          ],
        }),
      },
      env,
    );

    const r2 = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '44444444-4444-4444-8444-444444444442',
              entityType: 'anki_snapshot',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'anki-2027-01-18-ko-cp',
                date: '2027-01-18',
                deckName: 'Korean_Core',
                source: 'CONTENT_PROVIDER',
                baselineRemainingCount: null,
                latestRemainingCount: 12,
                cpDurationSec: 1100,
                manualDurationSec: 0,
                durationSec: 1100,
                newCount: 15,
                reviewCount: 45,
                correctCount: 41,
                lapsesCount: 3,
                updatedAtMs: 2000,
              },
            },
          ],
        }),
      },
      env,
    );

    expect(r2.status).toBe(200);
    const row = await db
      .prepare('SELECT * FROM anki_daily_snapshots WHERE date = ? AND deck_name = ?')
      .bind('2027-01-18', 'Korean_Core')
      .first<Record<string, unknown>>();
    expect(row?.source).toBe('MERGED');
    expect(row?.cp_duration_sec).toBe(1100);
    expect(row?.manual_duration_sec).toBe(900);
    expect(row?.duration_sec).toBe(1100);
    expect(row?.review_count).toBe(45);
    expect(row?.baseline_remaining_count).toBe(40);
    expect(row?.latest_remaining_count).toBe(12);
  });

  it('rolls back batch() atomically if sync_idempotency insert fails', async () => {
    const { db, env } = createTestEnv();
    db.failNextStatementOnMatch = 'INSERT INTO sync_idempotency';

    const res = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '55555555-5555-4555-8555-555555555555',
              entityType: 'daily_state',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                date: '2027-01-19',
                dayMode: 'CRUNCH',
                tierSnapshot: 'TIER_2_PRE_JOB',
                studyPhaseSnapshot: 'BASE_MATH_A',
                notes: 'Should roll back',
                updatedAtMs: 5000,
              },
            },
          ],
        }),
      },
      env,
    );

    expect(res.status).toBe(500);
    const row = await db.prepare('SELECT * FROM daily_state WHERE date = ?').bind('2027-01-19').first();
    expect(row).toBeNull();
  });

  it('pulls records updated since sinceMs with pagination', async () => {
    const { env } = createTestEnv();

    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '66666666-6666-4666-8666-666666666661',
              entityType: 'daily_state',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                date: '2027-01-20',
                dayMode: 'NORMAL',
                tierSnapshot: 'TIER_2_PRE_JOB',
                studyPhaseSnapshot: 'BASE_MATH_A',
                notes: 'Day 20',
                updatedAtMs: 100,
              },
            },
            {
              clientMutationId: '66666666-6666-4666-8666-666666666662',
              entityType: 'study_session',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'sess-1',
                date: '2027-01-20',
                pillar: 'CBSE',
                subjectId: '041',
                chapterId: 'ch-1',
                mode: 'SOLVE',
                durationSec: 2400,
                penVerified: true,
                createdAtMs: 150,
                updatedAtMs: 200,
                deletedAtMs: null,
              },
            },
          ],
        }),
      },
      env,
    );

    const p1 = await app.request('/v1/sync/pull?sinceMs=0&limit=1', { headers: AUTH_HEADERS }, env);
    expect(p1.status).toBe(200);
    const b1 = (await p1.json()) as {
      changes: Array<{ entityType: string; updatedAtMs: number }>;
      nextCursor: number;
      hasMore: boolean;
    };
    expect(b1.changes).toHaveLength(1);
    expect(b1.changes[0].entityType).toBe('daily_state');
    expect(b1.nextCursor).toBe(100);
    expect(b1.hasMore).toBe(true);

    const p2 = await app.request(
      `/v1/sync/pull?sinceMs=${b1.nextCursor}&limit=10`,
      { headers: AUTH_HEADERS },
      env,
    );
    const b2 = (await p2.json()) as {
      changes: Array<{ entityType: string; payloadJson: string }>;
      hasMore: boolean;
    };
    expect(b2.changes).toHaveLength(1);
    expect(b2.changes[0].entityType).toBe('study_session');
    expect(JSON.parse(b2.changes[0].payloadJson).penVerified).toBe(true);
    expect(b2.hasMore).toBe(false);
  });

  it('syncs study_session v2 telemetry and schedule_blocks', async () => {
    const { db, env } = createTestEnv();

    // Verify 8 seeded schedule blocks exist from 0002 migration
    const seeded = await db.prepare('SELECT COUNT(*) as cnt FROM schedule_blocks').first<{ cnt: number }>();
    expect(seeded?.cnt).toBe(8);

    const res = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '77777777-7777-4777-8777-777777777771',
              entityType: 'study_session',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'sess-v2-1',
                date: '2027-01-21',
                pillar: 'CBSE',
                subjectId: '041',
                chapterId: null,
                mode: 'SOLVE_PEN',
                durationSec: 4800,
                penVerified: true,
                loggedAtMs: 1700000000123,
                loggedHourIst: 11,
                modeTag: 'CRUNCH',
                customLabel: null,
                note: 'Integration pyqs',
                scheduledBlockId: 'sched_midday_cbse',
                logSource: 'CUSTOM_TIME',
                timeVarianceMin: 15,
                createdAtMs: 1700000000123,
                updatedAtMs: 1700000000123,
                deletedAtMs: null,
              },
            },
            {
              clientMutationId: '77777777-7777-4777-8777-777777777772',
              entityType: 'schedule_block',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'sched_custom_1',
                window: 'EVENING',
                startTimeIst: '19:00',
                title: 'Evening Physics Drill',
                pillar: 'CBSE',
                defaultKind: 'SOLVE_PEN',
                targetMin: 45,
                daysMask: 'ALL',
                isEnabled: true,
                sortOrder: 52,
                updatedAtMs: 1700000000200,
                deletedAtMs: null,
              },
            },
          ],
        }),
      },
      env,
    );

    expect(res.status).toBe(200);
    const pull = await app.request('/v1/sync/pull?sinceMs=1000&limit=10', { headers: AUTH_HEADERS }, env);
    expect(pull.status).toBe(200);
    const pullBody = (await pull.json()) as {
      changes: Array<{ entityType: string; entityId: string; payloadJson: string }>;
    };
    const sess = pullBody.changes.find((c) => c.entityType === 'study_session');
    const block = pullBody.changes.find((c) => c.entityType === 'schedule_block');
    expect(sess).toBeDefined();
    expect(JSON.parse(sess!.payloadJson).modeTag).toBe('CRUNCH');
    expect(JSON.parse(sess!.payloadJson).scheduledBlockId).toBe('sched_midday_cbse');
    expect(JSON.parse(sess!.payloadJson).logSource).toBe('CUSTOM_TIME');
    expect(JSON.parse(sess!.payloadJson).timeVarianceMin).toBe(15);
    expect(block).toBeDefined();
    expect(JSON.parse(block!.payloadJson).title).toBe('Evening Physics Drill');
  });
});
