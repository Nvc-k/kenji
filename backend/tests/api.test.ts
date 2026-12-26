import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { resolve } from 'node:path';
import type { DatabaseSync as DatabaseSyncType } from 'node:sqlite';
import { beforeEach, describe, expect, it } from 'vitest';
import app, { type Env } from '../src/index.js';

const require = createRequire(import.meta.url);
const { DatabaseSync } = require('node:sqlite') as typeof import('node:sqlite');

const API_KEY = 'test-kenji-secret-key';

class MockD1PreparedStatement {
  private readonly db: DatabaseSyncType;
  private readonly sql: string;
  private readonly params: unknown[];

  constructor(db: DatabaseSyncType, sql: string, params: unknown[] = []) {
    this.db = db;
    this.sql = sql;
    this.params = params;
  }

  bind(...values: unknown[]): D1PreparedStatement {
    return new MockD1PreparedStatement(
      this.db,
      this.sql,
      values
    ) as unknown as D1PreparedStatement;
  }

  private execAll(): Record<string, unknown>[] {
    const stmt = this.db.prepare(this.sql);
    return stmt.all(...(this.params as (string | number | null | Uint8Array)[])) as Record<
      string,
      unknown
    >[];
  }

  private execRun(): { changes: number | bigint; lastInsertRowid: number | bigint } {
    const stmt = this.db.prepare(this.sql);
    return stmt.run(...(this.params as (string | number | null | Uint8Array)[]));
  }

  async first<T = Record<string, unknown>>(colName?: string): Promise<T | null> {
    const rows = this.execAll();
    if (rows.length === 0) return null;
    if (colName) {
      return (rows[0][colName] as T) ?? null;
    }
    return rows[0] as T;
  }

  async all<T = Record<string, unknown>>(): Promise<D1Result<T>> {
    const trimmed = this.sql.trim().toUpperCase();
    if (
      trimmed.startsWith('SELECT') ||
      trimmed.startsWith('WITH') ||
      /\bRETURNING\b/.test(trimmed)
    ) {
      const results = this.execAll() as T[];
      return {
        results,
        success: true,
        meta: {
          duration: 0,
          size_after: 0,
          rows_read: results.length,
          rows_written: 0,
          last_row_id: 0,
          changed_db: false,
          changes: 0,
        },
      };
    }
    const info = this.execRun();
    const changes = Number(info.changes);
    return {
      results: [] as T[],
      success: true,
      meta: {
        duration: 0,
        size_after: 0,
        rows_read: 0,
        rows_written: changes,
        last_row_id: Number(info.lastInsertRowid),
        changed_db: changes > 0,
        changes,
      },
    };
  }

  async run<T = Record<string, unknown>>(): Promise<D1Result<T>> {
    return this.all<T>();
  }

  async raw<T = unknown[]>(): Promise<T[]> {
    const rows = this.execAll();
    return rows.map((r) => Object.values(r)) as T[];
  }
}

function createMockD1(): D1Database {
  const db = new DatabaseSync(':memory:');
  const migration1Sql = readFileSync(
    resolve(process.cwd(), 'migrations/0001_init.sql'),
    'utf-8'
  );
  const migration2Sql = readFileSync(
    resolve(process.cwd(), 'migrations/0002_errors.sql'),
    'utf-8'
  );
  const migration3Sql = readFileSync(
    resolve(process.cwd(), 'migrations/0003_anki_fields.sql'),
    'utf-8'
  );
  db.exec(migration1Sql);
  db.exec(migration2Sql);
  db.exec(migration3Sql);

  const mock = {
    prepare(query: string): D1PreparedStatement {
      return new MockD1PreparedStatement(db, query) as unknown as D1PreparedStatement;
    },
    async batch<T = unknown>(statements: D1PreparedStatement[]): Promise<D1Result<T>[]> {
      db.exec('BEGIN');
      try {
        const results: D1Result<T>[] = [];
        for (const stmt of statements) {
          results.push(await stmt.all<T>());
        }
        db.exec('COMMIT');
        return results;
      } catch (err) {
        db.exec('ROLLBACK');
        throw err;
      }
    },
    async exec(query: string): Promise<D1ExecResult> {
      db.exec(query);
      return { count: 1, duration: 0 };
    },
    async dump(): Promise<ArrayBuffer> {
      return new ArrayBuffer(0);
    },
  };

  return mock as unknown as D1Database;
}

describe('K.E.N.J.I. Worker API', () => {
  let env: Env;

  beforeEach(() => {
    env = {
      DB: createMockD1(),
      KENJI_API_KEY: API_KEY,
    };
  });

  function authHeaders(token = API_KEY) {
    return {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    };
  }

  it('allows GET /v1/health without auth and rejects missing/wrong Bearer tokens on /v1/*', async () => {
    const healthRes = await app.request('/v1/health', { method: 'GET' }, env);
    expect(healthRes.status).toBe(200);
    expect(await healthRes.json()).toEqual({ ok: true });

    const protectedPaths = [
      { path: '/v1/sync/pull?cursor=0', method: 'GET' },
      { path: '/v1/export.jsonl', method: 'GET' },
      { path: '/v1/sync/push', method: 'POST' },
      { path: '/v1/mcp', method: 'POST' },
    ];

    for (const req of protectedPaths) {
      const noAuth = await app.request(req.path, { method: req.method }, env);
      expect(noAuth.status).toBe(401);

      const badAuth = await app.request(
        req.path,
        { method: req.method, headers: { Authorization: 'Bearer wrong-key' } },
        env
      );
      expect(badAuth.status).toBe(401);
    }
  });

  it('handles sync/push applied, duplicate mutation_id, conflict on stale version, and soft-delete tombstones', async () => {
    const push1 = {
      mutations: [
        {
          mutation_id: 'mut-001',
          date: '2026-12-26',
          version: 1,
          day_type: 'weekday',
          schedule_tier: 'tier_2_open',
          day_mode: 'normal',
          active_lang: 'ko',
          energy: 4,
          note: 'Solid morning block',
          items: [
            {
              item_key: 'lang_morning_anki',
              pillar: 'lang',
              status: 'done',
              target_min: 12,
              actual_min: 15,
              lang: 'ko',
              new_cards: 12,
            },
            {
              item_key: 'lang_presleep_anki',
              pillar: 'lang',
              status: 'done',
              target_min: 10,
              actual_min: 10,
              lang: 'ko',
            },
            {
              item_key: 'cbse_study',
              pillar: 'cbse',
              status: 'done',
              target_min: 80,
              actual_min: 80,
              subject: 'math',
              problems: 14,
            },
            {
              item_key: 'tech_block',
              pillar: 'tech',
              status: 'done',
              target_min: 60,
              actual_min: 60,
              project: 'kenji',
              git_commit: true,
            },
          ],
          extras: [
            {
              id: 'ext-1',
              pillar: 'lang',
              label: 'Extra Korean podcast',
              min: 20,
              lang: 'ko',
              is_deleted: false,
            },
          ],
        },
      ],
    };

    const res1 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(push1) },
      env
    );
    expect(res1.status).toBe(200);
    expect(await res1.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-001',
          date: '2026-12-26',
          status: 'applied',
          sync_seq: 1,
          version: 1,
        },
      ],
    });

    // Duplicate mutation_id
    const resDup = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(push1) },
      env
    );
    expect(resDup.status).toBe(200);
    expect(await resDup.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-001',
          date: '2026-12-26',
          status: 'duplicate',
          sync_seq: 1,
          version: 1,
        },
      ],
    });

    // Conflict on stale version (version 1 <= server version 1)
    const stalePush = {
      mutations: [
        {
          ...push1.mutations[0],
          mutation_id: 'mut-002',
          version: 1,
          energy: 2,
        },
      ],
    };
    const resConflict = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(stalePush) },
      env
    );
    expect(resConflict.status).toBe(200);
    expect(await resConflict.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-002',
          date: '2026-12-26',
          status: 'conflict',
          sync_seq: 1,
          version: 1,
        },
      ],
    });

    // Version 2 with soft-deleted extra tombstone
    const v2Push = {
      mutations: [
        {
          ...push1.mutations[0],
          mutation_id: 'mut-003',
          version: 2,
          extras: [
            {
              id: 'ext-1',
              pillar: 'lang',
              label: 'Extra Korean podcast',
              min: 20,
              lang: 'ko',
              is_deleted: true,
            },
          ],
        },
      ],
    };
    const resV2 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(v2Push) },
      env
    );
    expect(resV2.status).toBe(200);
    expect(await resV2.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-003',
          date: '2026-12-26',
          status: 'applied',
          sync_seq: 2,
          version: 2,
        },
      ],
    });

    // Pull from cursor=0 includes soft-deleted tombstone
    const pull0 = await app.request(
      '/v1/sync/pull?cursor=0',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(pull0.status).toBe(200);
    const pullData = (await pull0.json()) as {
      cursor: number;
      logs: Array<{
        date: string;
        sync_seq: number;
        version: number;
        extras: Array<{ id: string; is_deleted: boolean }>;
      }>;
    };
    expect(pullData.cursor).toBe(2);
    expect(pullData.logs).toHaveLength(1);
    expect(pullData.logs[0].extras).toEqual([
      {
        id: 'ext-1',
        pillar: 'lang',
        label: 'Extra Korean podcast',
        min: 20,
        lang: 'ko',
        is_deleted: true,
      },
    ]);

    // Pull from cursor=2 returns empty delta
    const pull2 = await app.request(
      '/v1/sync/pull?cursor=2',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(pull2.status).toBe(200);
    expect(await pull2.json()).toEqual({ cursor: 2, logs: [], error_entries: [] });
  });

  it('exports empty and populated NDJSON matching app.md', async () => {
    const emptyRes = await app.request(
      '/v1/export.jsonl',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(emptyRes.status).toBe(200);
    expect(emptyRes.headers.get('Content-Type')).toContain('application/x-ndjson');
    expect(await emptyRes.text()).toBe('');

    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({
          mutations: [
            {
              mutation_id: 'mut-exp-1',
              date: '2026-12-26',
              version: 1,
              day_type: 'weekday',
              schedule_tier: 'tier_2_open',
              day_mode: 'normal',
              active_lang: 'ko',
              energy: 5,
              note: 'Anki ran over',
              items: [
                {
                  item_key: 'lang_morning_anki',
                  pillar: 'lang',
                  status: 'done',
                  target_min: 12,
                  actual_min: 14,
                  lang: 'ko',
                  new_cards: 12,
                },
                {
                  item_key: 'lang_presleep_anki',
                  pillar: 'lang',
                  status: 'done',
                  target_min: 10,
                  actual_min: 10,
                  lang: 'ko',
                },
                {
                  item_key: 'cbse_study',
                  pillar: 'cbse',
                  status: 'done',
                  target_min: 80,
                  actual_min: 75,
                  subject: 'phys',
                  problems: 11,
                },
                {
                  item_key: 'tech_block',
                  pillar: 'tech',
                  status: 'done',
                  target_min: 60,
                  actual_min: 45,
                  project: 'kenji',
                  git_commit: true,
                },
              ],
              extras: [
                {
                  id: 'e-live',
                  pillar: 'lang',
                  label: 'Listening',
                  min: 15,
                  lang: 'ko',
                  is_deleted: false,
                },
                {
                  id: 'e-dead',
                  pillar: 'lang',
                  label: 'Deleted extra',
                  min: 99,
                  lang: 'ko',
                  is_deleted: true,
                },
              ],
            },
          ],
        }),
      },
      env
    );

    const populatedRes = await app.request(
      '/v1/export.jsonl',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(populatedRes.status).toBe(200);
    const text = await populatedRes.text();
    const lines = text.trim().split('\n');
    expect(lines).toHaveLength(1);

    const parsed = JSON.parse(lines[0]);
    expect(parsed.date).toBe('2026-12-26');
    expect(parsed.day_type).toBe('weekday');
    expect(parsed.schedule_tier).toBe('tier_2_open');
    expect(parsed.day_mode).toBe('normal');
    expect(parsed.active_lang).toBe('ko');
    expect(parsed.energy).toBe(5);
    expect(parsed.note).toBe('Anki ran over');
    expect(parsed.extras).toEqual([
      { id: 'e-live', pillar: 'lang', label: 'Listening', min: 15, lang: 'ko' },
    ]);
    expect(parsed.mistakes).toEqual([]);
    expect(parsed.summary).toEqual({
      lang_total_min: 39,
      anki_total_min: 24,
      anki_over_22m: true,
      cbse_total_min: 75,
      cbse_total_problems: 11,
      tech_total_min: 45,
    });
  });

  it('POST /v1/mcp allows SELECT queries and rejects DROP/DELETE/INSERT/PRAGMA/WITH-write', async () => {
    await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({
          mutations: [
            {
              mutation_id: 'mut-mcp-1',
              date: '2026-12-26',
              version: 1,
              day_type: 'weekday',
              schedule_tier: 'tier_2_open',
              day_mode: 'normal',
              active_lang: 'ko',
              energy: 4,
              note: null,
              items: [],
              extras: [],
            },
          ],
        }),
      },
      env
    );

    const listRes = await app.request(
      '/v1/mcp',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'tools/list' }),
      },
      env
    );
    expect(listRes.status).toBe(200);
    const listJson = (await listRes.json()) as {
      result: { tools: Array<{ name: string }> };
    };
    expect(listJson.result.tools.map((t) => t.name)).toContain('query_kenji_sql');

    const selectRes = await app.request(
      '/v1/mcp',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({
          jsonrpc: '2.0',
          id: 2,
          method: 'tools/call',
          params: {
            name: 'query_kenji_sql',
            arguments: { sql: 'SELECT date, day_mode FROM daily_logs ORDER BY date ASC' },
          },
        }),
      },
      env
    );
    expect(selectRes.status).toBe(200);
    const selectJson = (await selectRes.json()) as {
      result?: { content: Array<{ type: string; text: string }> };
    };
    expect(selectJson.result?.content[0].text).toContain('2026-12-26');

    const replaceFnRes = await app.request(
      '/v1/mcp',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({
          jsonrpc: '2.0',
          id: 21,
          method: 'tools/call',
          params: {
            name: 'query_kenji_sql',
            arguments: { sql: "SELECT REPLACE('ab', 'a', 'c') AS replaced" },
          },
        }),
      },
      env
    );
    expect(replaceFnRes.status).toBe(200);
    const replaceFnJson = (await replaceFnRes.json()) as {
      result?: { content: Array<{ type: string; text: string }> };
      error?: { code: number };
    };
    expect(replaceFnJson.error).toBeUndefined();
    expect(replaceFnJson.result?.content[0].text).toContain('cb');

    const unsafeQueries = [
      'DROP TABLE daily_logs',
      'DELETE FROM daily_logs',
      "INSERT INTO settings (key, value) VALUES ('a', 'b')",
      'PRAGMA table_info(daily_logs)',
      'WITH d AS (SELECT date FROM daily_logs) DELETE FROM daily_logs WHERE date IN (SELECT date FROM d)',
      'SELECT 1; DROP TABLE daily_logs',
    ];

    for (const sql of unsafeQueries) {
      const badRes = await app.request(
        '/v1/mcp',
        {
          method: 'POST',
          headers: authHeaders(),
          body: JSON.stringify({
            jsonrpc: '2.0',
            id: 3,
            method: 'tools/call',
            params: { name: 'query_kenji_sql', arguments: { sql } },
          }),
        },
        env
      );
      expect(badRes.status).toBe(200);
      const badJson = (await badRes.json()) as { error?: { code: number } };
      expect(badJson.error).toBeDefined();
    }
  });

  it('rejects invalid version values with 400 on POST /v1/sync/push', async () => {
    const invalidVersions = [-1, 1.5, null, '1', Number.NaN];
    for (const version of invalidVersions) {
      const res = await app.request(
        '/v1/sync/push',
        {
          method: 'POST',
          headers: authHeaders(),
          body: JSON.stringify({
            mutations: [
              {
                mutation_id: 'mut-bad-ver',
                date: '2026-12-26',
                version,
                day_type: 'weekday',
                schedule_tier: 'tier_2_open',
                day_mode: 'normal',
                active_lang: 'ko',
                energy: 3,
                note: null,
                items: [],
                extras: [],
              },
            ],
          }),
        },
        env
      );
      expect(res.status).toBe(400);
    }
  });

  it('pushes, pulls, soft-deletes, and exports error_entries (mistakes and app errors)', async () => {
    const pushV1 = {
      mutations: [
        {
          mutation_id: 'mut-err-1',
          date: '2026-12-26',
          version: 1,
          day_type: 'weekday',
          schedule_tier: 'tier_2_open',
          day_mode: 'normal',
          active_lang: 'ko',
          energy: 4,
          note: 'Logged mistakes and app error',
          items: [],
          extras: [],
          error_entries: [
            {
              id: 'err-mistake-1',
              date: '2026-12-26',
              kind: 'mistake',
              category: 'cbse_math',
              title: 'Sign flip in integration by parts',
              detail: 'Forgot minus sign on second term',
              fix_note: 'Write u, dv, du, v table before substituting',
              is_deleted: false,
              created_at: '2026-12-26T08:30:00Z',
            },
            {
              id: 'err-mistake-2',
              date: '2026-12-26',
              kind: 'mistake',
              category: 'ko_vocab',
              title: 'Confused 보내다 vs 받다',
              detail: 'Used send instead of receive',
              fix_note: 'Added context sentence to Anki',
              is_deleted: false,
              created_at: '2026-12-26T09:00:00Z',
            },
            {
              id: 'err-app-1',
              date: '2026-12-26',
              kind: 'app_error',
              category: 'sync',
              title: 'Timeout on background sync',
              detail: 'SocketTimeoutException after 10s',
              fix_note: 'Retried on next foreground',
              is_deleted: false,
              created_at: '2026-12-26T09:15:00Z',
            },
          ],
        },
      ],
    };

    const res1 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(pushV1) },
      env
    );
    expect(res1.status).toBe(200);
    expect(await res1.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-err-1',
          date: '2026-12-26',
          status: 'applied',
          sync_seq: 1,
          version: 1,
        },
      ],
    });

    // Pull from cursor=0 returns all 3 error_entries with sync_seq=1
    const pull1 = await app.request(
      '/v1/sync/pull?cursor=0',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(pull1.status).toBe(200);
    const pull1Json = (await pull1.json()) as {
      cursor: number;
      logs: unknown[];
      error_entries: Array<{
        id: string;
        date: string;
        kind: string;
        category: string;
        title: string;
        detail: string;
        fix_note: string;
        sync_seq: number;
        is_deleted: boolean;
        created_at: string;
      }>;
    };
    expect(pull1Json.cursor).toBe(1);
    expect(pull1Json.error_entries).toEqual([
      {
        id: 'err-app-1',
        date: '2026-12-26',
        kind: 'app_error',
        category: 'sync',
        title: 'Timeout on background sync',
        detail: 'SocketTimeoutException after 10s',
        fix_note: 'Retried on next foreground',
        sync_seq: 1,
        is_deleted: false,
        created_at: '2026-12-26T09:15:00Z',
      },
      {
        id: 'err-mistake-1',
        date: '2026-12-26',
        kind: 'mistake',
        category: 'cbse_math',
        title: 'Sign flip in integration by parts',
        detail: 'Forgot minus sign on second term',
        fix_note: 'Write u, dv, du, v table before substituting',
        sync_seq: 1,
        is_deleted: false,
        created_at: '2026-12-26T08:30:00Z',
      },
      {
        id: 'err-mistake-2',
        date: '2026-12-26',
        kind: 'mistake',
        category: 'ko_vocab',
        title: 'Confused 보내다 vs 받다',
        detail: 'Used send instead of receive',
        fix_note: 'Added context sentence to Anki',
        sync_seq: 1,
        is_deleted: false,
        created_at: '2026-12-26T09:00:00Z',
      },
    ]);

    // Soft-delete err-mistake-2 in version 2
    const pushV2 = {
      mutations: [
        {
          ...pushV1.mutations[0],
          mutation_id: 'mut-err-2',
          version: 2,
          error_entries: [
            {
              id: 'err-mistake-2',
              date: '2026-12-26',
              kind: 'mistake',
              category: 'ko_vocab',
              title: 'Confused 보내다 vs 받다',
              detail: 'Used send instead of receive',
              fix_note: 'Added context sentence to Anki',
              is_deleted: true,
              created_at: '2026-12-26T09:00:00Z',
            },
          ],
        },
      ],
    };

    const res2 = await app.request(
      '/v1/sync/push',
      { method: 'POST', headers: authHeaders(), body: JSON.stringify(pushV2) },
      env
    );
    expect(res2.status).toBe(200);
    expect(await res2.json()).toEqual({
      results: [
        {
          mutation_id: 'mut-err-2',
          date: '2026-12-26',
          status: 'applied',
          sync_seq: 2,
          version: 2,
        },
      ],
    });

    // Pull from cursor=1 returns only the updated tombstone with sync_seq=2
    const pull2 = await app.request(
      '/v1/sync/pull?cursor=1',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(pull2.status).toBe(200);
    const pull2Json = (await pull2.json()) as {
      cursor: number;
      error_entries: Array<{ id: string; sync_seq: number; is_deleted: boolean }>;
    };
    expect(pull2Json.cursor).toBe(2);
    expect(pull2Json.error_entries).toHaveLength(1);
    expect(pull2Json.error_entries[0]).toMatchObject({
      id: 'err-mistake-2',
      sync_seq: 2,
      is_deleted: true,
    });

    // Export JSONL includes only non-deleted kind='mistake' entries in mistakes array
    const exportRes = await app.request(
      '/v1/export.jsonl',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(exportRes.status).toBe(200);
    const exportLines = (await exportRes.text()).trim().split('\n');
    expect(exportLines).toHaveLength(1);
    const exported = JSON.parse(exportLines[0]);
    expect(exported.mistakes).toEqual([
      {
        id: 'err-mistake-1',
        category: 'cbse_math',
        title: 'Sign flip in integration by parts',
        detail: 'Forgot minus sign on second term',
        fix_note: 'Write u, dv, du, v table before substituting',
      },
    ]);
  });

  it('round-trips deck, reviewed, correct, and logged_at on log_items through push, pull, and export.jsonl', async () => {
    const pushRes = await app.request(
      '/v1/sync/push',
      {
        method: 'POST',
        headers: authHeaders(),
        body: JSON.stringify({
          mutations: [
            {
              mutation_id: 'mut-anki-1',
              date: '2026-12-27',
              version: 1,
              day_type: 'weekday',
              schedule_tier: 'tier_2_open',
              day_mode: 'normal',
              active_lang: 'ko',
              energy: 4,
              note: 'Anki deck metrics',
              items: [
                {
                  item_key: 'lang_morning_anki',
                  pillar: 'lang',
                  status: 'done',
                  target_min: 12,
                  actual_min: 14,
                  lang: 'ko',
                  new_cards: 10,
                  deck: 'Korean::Core2k',
                  reviewed: 42,
                  correct: 38,
                  logged_at: '2026-12-27T07:30:00Z',
                },
                {
                  item_key: 'cbse_study',
                  pillar: 'cbse',
                  status: 'done',
                  target_min: 80,
                  actual_min: 80,
                  subject: 'math',
                  problems: 12,
                },
              ],
              extras: [],
            },
          ],
        }),
      },
      env
    );
    expect(pushRes.status).toBe(200);

    const pullRes = await app.request(
      '/v1/sync/pull?cursor=0',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(pullRes.status).toBe(200);
    const pullJson = (await pullRes.json()) as {
      logs: Array<{
        items: Array<{
          item_key: string;
          deck: string | null;
          reviewed: number | null;
          correct: number | null;
          logged_at: string | null;
        }>;
      }>;
    };
    expect(pullJson.logs).toHaveLength(1);
    const pullAnki = pullJson.logs[0].items.find((i) => i.item_key === 'lang_morning_anki');
    const pullCbse = pullJson.logs[0].items.find((i) => i.item_key === 'cbse_study');
    expect(pullAnki).toMatchObject({
      item_key: 'lang_morning_anki',
      deck: 'Korean::Core2k',
      reviewed: 42,
      correct: 38,
      logged_at: '2026-12-27T07:30:00Z',
    });
    expect(pullCbse).toMatchObject({
      item_key: 'cbse_study',
      deck: null,
      reviewed: null,
      correct: null,
      logged_at: null,
    });

    const exportRes = await app.request(
      '/v1/export.jsonl',
      { method: 'GET', headers: { Authorization: `Bearer ${API_KEY}` } },
      env
    );
    expect(exportRes.status).toBe(200);
    const lines = (await exportRes.text()).trim().split('\n');
    expect(lines).toHaveLength(1);
    const exported = JSON.parse(lines[0]) as {
      items: Array<Record<string, unknown>>;
    };
    const exportAnki = exported.items.find((i) => i.item_key === 'lang_morning_anki');
    const exportCbse = exported.items.find((i) => i.item_key === 'cbse_study');
    expect(exportAnki).toMatchObject({
      item_key: 'lang_morning_anki',
      deck: 'Korean::Core2k',
      reviewed: 42,
      correct: 38,
      logged_at: '2026-12-27T07:30:00Z',
    });
    expect(exportCbse).toBeDefined();
    expect(exportCbse).not.toHaveProperty('deck');
    expect(exportCbse).not.toHaveProperty('reviewed');
    expect(exportCbse).not.toHaveProperty('correct');
    expect(exportCbse).not.toHaveProperty('logged_at');
  });
});
