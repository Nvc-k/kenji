import { describe, expect, it } from 'vitest';
import app from '../src/index';
import { createTestEnv } from './mockD1';

const AUTH_HEADERS = {
  Authorization: 'Bearer test-secret-token-12345',
  'Content-Type': 'application/json',
};

describe('Summary & Export', () => {
  it('computes IST-day summary including Pen>Screen deficit and due errors', async () => {
    const { env } = createTestEnv();

    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          mutations: [
            {
              clientMutationId: '77777777-7777-4777-8777-777777777771',
              entityType: 'daily_state',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                date: '2027-01-25',
                dayMode: 'NORMAL',
                tierSnapshot: 'TIER_2_PRE_JOB',
                studyPhaseSnapshot: 'BASE_MATH_A',
                notes: '',
                updatedAtMs: 1000,
              },
            },
            {
              clientMutationId: '77777777-7777-4777-8777-777777777772',
              entityType: 'study_session',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 's-vid',
                date: '2027-01-25',
                pillar: 'CBSE',
                subjectId: '041',
                chapterId: null,
                mode: 'VIDEO',
                durationSec: 1200,
                penVerified: false,
                createdAtMs: 1000,
                updatedAtMs: 1000,
              },
            },
            {
              clientMutationId: '77777777-7777-4777-8777-777777777773',
              entityType: 'study_session',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 's-solve',
                date: '2027-01-25',
                pillar: 'CBSE',
                subjectId: '041',
                chapterId: null,
                mode: 'SOLVE',
                durationSec: 1800,
                penVerified: true,
                createdAtMs: 1000,
                updatedAtMs: 1000,
              },
            },
            {
              clientMutationId: '77777777-7777-4777-8777-777777777774',
              entityType: 'error_entry',
              op: 'UPSERT',
              baseUpdatedAtMs: 0,
              payload: {
                id: 'e-due',
                subjectId: '041',
                chapterId: 'ch-1',
                promptRef: 'Q1',
                mistakeType: 'CONCEPT',
                note: '',
                createdDateIst: '2027-01-22',
                dueResolveAt: '2027-01-25',
                status: 'PENDING_RESOLVE',
                resolveAttempts: 0,
                updatedAtMs: 1000,
              },
            },
          ],
        }),
      },
      env,
    );

    const res = await app.request('/v1/summary?date=2027-01-25', { headers: AUTH_HEADERS }, env);
    expect(res.status).toBe(200);
    const body = (await res.json()) as {
      date: string;
      dayMode: string;
      cbseSec: number;
      videoSec: number;
      solveSec: number;
      penDeficitSec: number;
      errorsDueCount: number;
    };

    expect(body.date).toBe('2027-01-25');
    expect(body.dayMode).toBe('NORMAL');
    expect(body.cbseSec).toBe(3000);
    expect(body.videoSec).toBe(1200);
    expect(body.solveSec).toBe(1800);
    // 2 * 1200 - 1800 = 600
    expect(body.penDeficitSec).toBe(600);
    expect(body.errorsDueCount).toBe(1);
  });

  it('exports seeded and synced rows as NDJSON on /v1/export.jsonl', async () => {
    const { env } = createTestEnv();
    const res = await app.request('/v1/export.jsonl', { headers: AUTH_HEADERS }, env);
    expect(res.status).toBe(200);
    expect(res.headers.get('Content-Type')).toContain('application/x-ndjson');
    const text = await res.text();
    const lines = text.trim().split('\n').map((l) => JSON.parse(l) as { table: string; row: unknown });
    const subjectLines = lines.filter((l) => l.table === 'cbse_subjects');
    expect(subjectLines).toHaveLength(6);
  });
});
