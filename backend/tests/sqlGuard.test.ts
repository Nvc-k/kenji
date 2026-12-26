import { describe, expect, it } from 'vitest';
import app from '../src/index';
import { validateAndSanitizeSql } from '../src/mcp/sqlGuard';
import { createTestEnv } from './mockD1';

const AUTH_HEADERS = {
  Authorization: 'Bearer test-secret-token-12345',
  'Content-Type': 'application/json',
};

describe('sqlGuard adversarial security tests', () => {
  it('blocks line comments (--) hiding DROP TABLE or UNION', () => {
    const r1 = validateAndSanitizeSql(
      'SELECT * FROM cbse_subjects; -- comment\nDROP TABLE cbse_subjects',
    );
    expect(r1.ok).toBe(false);

    const r2 = validateAndSanitizeSql(
      'SELECT id FROM cbse_subjects -- hidden\nUNION SELECT name FROM sqlite_master LIMIT 10',
    );
    expect(r2.ok).toBe(false);
  });

  it('blocks /* */ block comments hiding forbidden keywords or split tokens', () => {
    const r1 = validateAndSanitizeSql(
      'SELECT * FROM cbse_subjects /* ; DROP TABLE cbse_subjects */ LIMIT 10',
    );
    // Comment is stripped, leaving valid SELECT
    expect(r1.ok).toBe(true);

    const r2 = validateAndSanitizeSql(
      'SELECT /* comment */ * FROM sqlite_master LIMIT 10',
    );
    expect(r2.ok).toBe(false);
    if (!r2.ok) expect(r2.code).toBe('FORBIDDEN_SYSTEM_TABLE');

    const r3 = validateAndSanitizeSql(
      '/* comment */ DROP /* x */ TABLE cbse_subjects',
    );
    expect(r3.ok).toBe(false);
  });

  it('blocks UNION SELECT attacks', () => {
    const res = validateAndSanitizeSql(
      'SELECT id FROM cbse_subjects UNION SELECT id FROM deadlines LIMIT 10',
    );
    expect(res.ok).toBe(false);
    if (!res.ok) expect(res.code).toBe('FORBIDDEN_KEYWORD');
  });

  it('blocks sqlite_master / sqlite_schema / PRAGMA', () => {
    const r1 = validateAndSanitizeSql('SELECT name FROM sqlite_master LIMIT 10');
    expect(r1.ok).toBe(false);

    const r2 = validateAndSanitizeSql('SELECT name FROM sqlite_schema LIMIT 10');
    expect(r2.ok).toBe(false);

    const r3 = validateAndSanitizeSql('PRAGMA table_info(cbse_subjects)');
    expect(r3.ok).toBe(false);
  });

  it('blocks DDL and DML statements', () => {
    for (const bad of [
      'DROP TABLE cbse_subjects',
      'DELETE FROM study_sessions',
      'UPDATE cbse_subjects SET practical_banked = 0',
      "INSERT INTO daily_state (date, day_mode, tier_snapshot, study_phase_snapshot, notes, updated_at_ms) VALUES ('2027-01-01','NORMAL','TIER_2_PRE_JOB','BASE_MATH_A','',1)",
      'ATTACH DATABASE ":memory:" AS evil',
    ]) {
      const res = validateAndSanitizeSql(bad);
      expect(res.ok).toBe(false);
    }
  });

  it('enforces LIMIT <= 200 and wraps queries missing LIMIT', () => {
    const rTooHigh = validateAndSanitizeSql('SELECT * FROM cbse_subjects LIMIT 201');
    expect(rTooHigh.ok).toBe(false);
    if (!rTooHigh.ok) expect(rTooHigh.code).toBe('LIMIT_EXCEEDED');

    const rMissing = validateAndSanitizeSql('SELECT id, name FROM cbse_subjects');
    expect(rMissing.ok).toBe(true);
    if (rMissing.ok) {
      expect(rMissing.sql).toBe('SELECT * FROM (SELECT id, name FROM cbse_subjects) LIMIT 200');
    }
  });

  it('allows valid WITH CTE + SELECT on allowlisted tables', () => {
    const res = validateAndSanitizeSql(
      'WITH subs AS (SELECT id, name FROM cbse_subjects) SELECT * FROM subs LIMIT 6',
    );
    expect(res.ok).toBe(true);
  });
});

describe('POST /v1/mcp', () => {
  it('executes query_kenji_sql on seeded cbse_subjects and rejects injection', async () => {
    const { env } = createTestEnv();

    const okRes = await app.request(
      '/v1/mcp',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          jsonrpc: '2.0',
          id: 1,
          method: 'tools/call',
          params: {
            name: 'query_kenji_sql',
            arguments: { sql: 'SELECT id, practical_banked FROM cbse_subjects ORDER BY id' },
          },
        }),
      },
      env,
    );
    expect(okRes.status).toBe(200);
    const okBody = (await okRes.json()) as {
      result: { isError?: boolean; content: Array<{ text: string }> };
    };
    expect(okBody.result.isError).toBeUndefined();
    const rows = JSON.parse(okBody.result.content[0].text) as Array<{ id: string }>;
    expect(rows).toHaveLength(6);

    const badRes = await app.request(
      '/v1/mcp',
      {
        method: 'POST',
        headers: AUTH_HEADERS,
        body: JSON.stringify({
          jsonrpc: '2.0',
          id: 2,
          method: 'tools/call',
          params: {
            name: 'query_kenji_sql',
            arguments: { sql: 'SELECT * FROM sqlite_master LIMIT 10' },
          },
        }),
      },
      env,
    );
    const badBody = (await badRes.json()) as { result: { isError?: boolean } };
    expect(badBody.result.isError).toBe(true);
  });
});
