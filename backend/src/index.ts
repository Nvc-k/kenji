import { Hono } from 'hono';

export interface Env {
  DB: D1Database;
  KENJI_API_KEY: string;
}

export interface SyncLogItemInput {
  item_key: string;
  pillar: string;
  status: string;
  target_min: number;
  actual_min: number;
  skip_reason?: string | null;
  lang?: string | null;
  new_cards?: number | null;
  subject?: string | null;
  problems?: number | null;
  project?: string | null;
  git_commit?: boolean | number | null;
  deck?: string | null;
  reviewed?: number | null;
  correct?: number | null;
  logged_at?: string | null;
}

export interface SyncExtraInput {
  id: string;
  pillar: string;
  label: string;
  min: number;
  lang?: string | null;
  is_deleted: boolean | number;
}

export interface SyncErrorEntryInput {
  id: string;
  date: string;
  kind: string;
  category: string;
  title: string;
  detail?: string;
  fix_note?: string;
  is_deleted: boolean | number;
  created_at: string;
}

export interface SyncMutationInput {
  mutation_id: string;
  date: string;
  version: number;
  day_type: string;
  schedule_tier: string;
  day_mode: string;
  active_lang: string;
  energy: number;
  note: string | null;
  items: SyncLogItemInput[];
  extras: SyncExtraInput[];
  error_entries?: SyncErrorEntryInput[];
}

interface DailyLogRow {
  date: string;
  sync_seq: number;
  version: number;
  day_type: string | null;
  schedule_tier: string | null;
  day_mode: string | null;
  active_lang: string | null;
  energy: number | null;
  note: string | null;
  updated_at: string | null;
}

interface LogItemRow {
  id: string;
  date: string;
  item_key: string;
  pillar: string;
  status: string;
  target_min: number;
  actual_min: number;
  skip_reason: string | null;
  lang: string | null;
  new_cards: number | null;
  subject: string | null;
  problems: number | null;
  project: string | null;
  git_commit: number | null;
  deck: string | null;
  reviewed: number | null;
  correct: number | null;
  logged_at: string | null;
}

interface ExtraRow {
  id: string;
  date: string;
  pillar: string;
  label: string;
  min: number;
  lang: string | null;
  is_deleted: number;
}

interface ErrorEntryRow {
  id: string;
  date: string;
  kind: string;
  category: string;
  title: string;
  detail: string;
  fix_note: string;
  sync_seq: number;
  is_deleted: number;
  created_at: string;
}

interface DailySummaryRow {
  date: string;
  lang_total_min: number;
  anki_total_min: number;
  anki_over_22m: number;
  cbse_total_min: number;
  cbse_total_problems: number;
  tech_total_min: number;
}

function timingSafeEqualString(a: string, b: string): boolean {
  const encoder = new TextEncoder();
  const aBytes = encoder.encode(a);
  const bBytes = encoder.encode(b);
  const maxLen = Math.max(aBytes.length, bBytes.length);
  let diff = aBytes.length ^ bBytes.length;
  for (let i = 0; i < maxLen; i++) {
    diff |= (aBytes[i] ?? 0) ^ (bBytes[i] ?? 0);
  }
  return diff === 0;
}

function validateReadOnlySql(rawSql: string): { ok: true; sql: string } | { ok: false; reason: string } {
  const trimmed = rawSql.trim().replace(/;+\s*$/, '');
  if (!trimmed) {
    return { ok: false, reason: 'Empty SQL query' };
  }

  // Strip string literals and comments before checking for multiple statements or write keywords
  const stripped = trimmed
    .replace(/--[^\n]*/g, ' ')
    .replace(/\/\*[\s\S]*?\*\//g, ' ')
    .replace(/'(?:''|[^'])*'/g, "''")
    .replace(/"(?:""|[^"])*"/g, '""');

  if (stripped.includes(';')) {
    return { ok: false, reason: 'Multiple SQL statements are not allowed' };
  }

  const upper = stripped.trim().toUpperCase();
  if (!upper.startsWith('SELECT') && !upper.startsWith('WITH')) {
    return { ok: false, reason: 'Only SELECT queries are allowed' };
  }

  const forbidden =
    /\b(INSERT|UPDATE|DELETE|DROP|ALTER|CREATE|REPLACE\s+INTO|ATTACH|DETACH|VACUUM|REINDEX|PRAGMA|BEGIN|COMMIT|ROLLBACK|SAVEPOINT|RELEASE)\b/;
  if (forbidden.test(upper)) {
    return { ok: false, reason: 'Write, DDL, or PRAGMA statements are not allowed' };
  }

  return { ok: true, sql: trimmed };
}

function formatLogItemForPull(row: LogItemRow) {
  return {
    item_key: row.item_key,
    pillar: row.pillar,
    status: row.status,
    target_min: row.target_min,
    actual_min: row.actual_min,
    skip_reason: row.skip_reason,
    lang: row.lang,
    new_cards: row.new_cards,
    subject: row.subject,
    problems: row.problems,
    project: row.project,
    git_commit: row.git_commit == null ? null : Boolean(row.git_commit),
    deck: row.deck,
    reviewed: row.reviewed,
    correct: row.correct,
    logged_at: row.logged_at,
  };
}

function formatLogItemForExport(row: LogItemRow) {
  return {
    item_key: row.item_key,
    pillar: row.pillar,
    status: row.status,
    target_min: row.target_min,
    actual_min: row.actual_min,
    skip_reason: row.skip_reason,
    lang: row.lang,
    new_cards: row.new_cards,
    subject: row.subject,
    problems: row.problems,
    project: row.project,
    git_commit: row.git_commit == null ? null : Boolean(row.git_commit),
    ...(row.deck != null ? { deck: row.deck } : {}),
    ...(row.reviewed != null ? { reviewed: row.reviewed } : {}),
    ...(row.correct != null ? { correct: row.correct } : {}),
    ...(row.logged_at != null ? { logged_at: row.logged_at } : {}),
  };
}

function formatExtraForPull(row: ExtraRow) {
  return {
    id: row.id,
    pillar: row.pillar,
    label: row.label,
    min: row.min,
    lang: row.lang,
    is_deleted: Boolean(row.is_deleted),
  };
}

function formatExtraForExport(row: ExtraRow) {
  return {
    id: row.id,
    pillar: row.pillar,
    label: row.label,
    min: row.min,
    ...(row.lang != null ? { lang: row.lang } : {}),
  };
}

function formatErrorEntryForPull(row: ErrorEntryRow) {
  return {
    id: row.id,
    date: row.date,
    kind: row.kind,
    category: row.category,
    title: row.title,
    detail: row.detail,
    fix_note: row.fix_note,
    sync_seq: row.sync_seq,
    is_deleted: Boolean(row.is_deleted),
    created_at: row.created_at,
  };
}

function formatMistakeForExport(row: ErrorEntryRow) {
  return {
    id: row.id,
    category: row.category,
    title: row.title,
    detail: row.detail,
    fix_note: row.fix_note,
  };
}

const app = new Hono<{ Bindings: Env }>();

// Constant-time Bearer auth on all /v1/* except GET /v1/health
app.use('/v1/*', async (c, next) => {
  if (c.req.path === '/v1/health' && c.req.method === 'GET') {
    return next();
  }

  const expectedKey = c.env.KENJI_API_KEY;
  if (!expectedKey) {
    return c.json({ error: 'Server auth not configured' }, 401);
  }

  const authHeader = c.req.header('Authorization') ?? '';
  if (!authHeader.startsWith('Bearer ')) {
    return c.json({ error: 'Unauthorized' }, 401);
  }

  const token = authHeader.slice('Bearer '.length);
  if (!timingSafeEqualString(token, expectedKey)) {
    return c.json({ error: 'Unauthorized' }, 401);
  }

  return next();
});

app.get('/v1/health', (c) => {
  return c.json({ ok: true }, 200);
});

app.post('/v1/sync/push', async (c) => {
  let body: { mutations?: SyncMutationInput[] };
  try {
    body = await c.req.json();
  } catch {
    return c.json({ error: 'Invalid JSON body' }, 400);
  }

  if (!body || !Array.isArray(body.mutations)) {
    return c.json({ error: 'Missing mutations array' }, 400);
  }

  const results: Array<{
    mutation_id: string;
    date: string;
    status: 'applied' | 'duplicate' | 'conflict';
    sync_seq: number;
    version: number;
  }> = [];

  for (const m of body.mutations) {
    if (
      !m ||
      typeof m.mutation_id !== 'string' ||
      typeof m.date !== 'string' ||
      !Number.isInteger(m.version) ||
      m.version < 0
    ) {
      return c.json({ error: 'Invalid mutation payload' }, 400);
    }

    // 1. Idempotency check
    const seen = await c.env.DB.prepare(
      'SELECT mutation_id FROM sync_mutations WHERE mutation_id = ?'
    )
      .bind(m.mutation_id)
      .first<{ mutation_id: string }>();

    const existingLog = await c.env.DB.prepare(
      'SELECT sync_seq, version FROM daily_logs WHERE date = ?'
    )
      .bind(m.date)
      .first<{ sync_seq: number; version: number }>();

    if (seen) {
      results.push({
        mutation_id: m.mutation_id,
        date: m.date,
        status: 'duplicate',
        sync_seq: existingLog?.sync_seq ?? 0,
        version: existingLog?.version ?? m.version,
      });
      continue;
    }

    // 2. Optimistic version check
    if (existingLog && m.version <= existingLog.version) {
      results.push({
        mutation_id: m.mutation_id,
        date: m.date,
        status: 'conflict',
        sync_seq: existingLog.sync_seq,
        version: existingLog.version,
      });
      continue;
    }

    // 3. Atomic sync_seq + conditional upsert via D1 batch (no BEGIN/COMMIT)
    const nowIso = new Date().toISOString();

    const statements: D1PreparedStatement[] = [
      c.env.DB.prepare('INSERT OR IGNORE INTO sync_state (id, last_seq) VALUES (1, 0)'),
      c.env.DB.prepare(
        'UPDATE sync_state SET last_seq = last_seq + 1 WHERE id = 1 RETURNING last_seq'
      ),
      c.env.DB.prepare(
        `DELETE FROM log_items
         WHERE date = ?
           AND NOT EXISTS (SELECT 1 FROM sync_mutations WHERE mutation_id = ?)
           AND COALESCE((SELECT version FROM daily_logs WHERE date = ?), -1) < ?`
      ).bind(m.date, m.mutation_id, m.date, m.version),
      c.env.DB.prepare(
        `INSERT INTO daily_logs (
          date, sync_seq, version, day_type, schedule_tier, day_mode, active_lang, energy, note, updated_at
        )
        SELECT ?, (SELECT last_seq FROM sync_state WHERE id = 1), ?, ?, ?, ?, ?, ?, ?, ?
        WHERE NOT EXISTS (SELECT 1 FROM sync_mutations WHERE mutation_id = ?)
        ON CONFLICT(date) DO UPDATE SET
          sync_seq = excluded.sync_seq,
          version = excluded.version,
          day_type = excluded.day_type,
          schedule_tier = excluded.schedule_tier,
          day_mode = excluded.day_mode,
          active_lang = excluded.active_lang,
          energy = excluded.energy,
          note = excluded.note,
          updated_at = excluded.updated_at
        WHERE excluded.version > daily_logs.version`
      ).bind(
        m.date,
        m.version,
        m.day_type ?? null,
        m.schedule_tier ?? null,
        m.day_mode ?? null,
        m.active_lang ?? null,
        m.energy ?? null,
        m.note ?? null,
        nowIso,
        m.mutation_id
      ),
    ];

    for (const item of m.items ?? []) {
      const itemId = `${m.date}:${item.item_key}`;
      const gitCommitVal = item.git_commit == null ? null : item.git_commit ? 1 : 0;
      statements.push(
        c.env.DB.prepare(
          `INSERT INTO log_items (
            id, date, item_key, pillar, status, target_min, actual_min,
            skip_reason, lang, new_cards, subject, problems, project, git_commit,
            deck, reviewed, correct, logged_at
          )
          SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
          WHERE NOT EXISTS (SELECT 1 FROM sync_mutations WHERE mutation_id = ?)
            AND COALESCE((SELECT version FROM daily_logs WHERE date = ?), -1) = ?
          ON CONFLICT(date, item_key) DO UPDATE SET
            pillar = excluded.pillar,
            status = excluded.status,
            target_min = excluded.target_min,
            actual_min = excluded.actual_min,
            skip_reason = excluded.skip_reason,
            lang = excluded.lang,
            new_cards = excluded.new_cards,
            subject = excluded.subject,
            problems = excluded.problems,
            project = excluded.project,
            git_commit = excluded.git_commit,
            deck = excluded.deck,
            reviewed = excluded.reviewed,
            correct = excluded.correct,
            logged_at = excluded.logged_at`
        ).bind(
          itemId,
          m.date,
          item.item_key,
          item.pillar,
          item.status,
          item.target_min ?? 0,
          item.actual_min ?? 0,
          item.skip_reason ?? null,
          item.lang ?? null,
          item.new_cards ?? null,
          item.subject ?? null,
          item.problems ?? null,
          item.project ?? null,
          gitCommitVal,
          item.deck ?? null,
          item.reviewed ?? null,
          item.correct ?? null,
          item.logged_at ?? null,
          m.mutation_id,
          m.date,
          m.version
        )
      );
    }

    for (const extra of m.extras ?? []) {
      const isDeletedVal = extra.is_deleted ? 1 : 0;
      statements.push(
        c.env.DB.prepare(
          `INSERT INTO extras (id, date, pillar, label, min, lang, is_deleted)
          SELECT ?, ?, ?, ?, ?, ?, ?
          WHERE NOT EXISTS (SELECT 1 FROM sync_mutations WHERE mutation_id = ?)
            AND COALESCE((SELECT version FROM daily_logs WHERE date = ?), -1) = ?
          ON CONFLICT(id) DO UPDATE SET
            pillar = excluded.pillar,
            label = excluded.label,
            min = excluded.min,
            lang = excluded.lang,
            is_deleted = excluded.is_deleted`
        ).bind(
          extra.id,
          m.date,
          extra.pillar,
          extra.label,
          extra.min ?? 0,
          extra.lang ?? null,
          isDeletedVal,
          m.mutation_id,
          m.date,
          m.version
        )
      );
    }

    for (const entry of m.error_entries ?? []) {
      const isDeletedVal = entry.is_deleted ? 1 : 0;
      statements.push(
        c.env.DB.prepare(
          `INSERT INTO error_entries (
            id, date, kind, category, title, detail, fix_note, sync_seq, is_deleted, created_at
          )
          SELECT ?, ?, ?, ?, ?, ?, ?, (SELECT last_seq FROM sync_state WHERE id = 1), ?, ?
          WHERE NOT EXISTS (SELECT 1 FROM sync_mutations WHERE mutation_id = ?)
            AND COALESCE((SELECT version FROM daily_logs WHERE date = ?), -1) = ?
          ON CONFLICT(id) DO UPDATE SET
            date = excluded.date,
            kind = excluded.kind,
            category = excluded.category,
            title = excluded.title,
            detail = excluded.detail,
            fix_note = excluded.fix_note,
            sync_seq = excluded.sync_seq,
            is_deleted = excluded.is_deleted,
            created_at = excluded.created_at`
        ).bind(
          entry.id,
          entry.date ?? m.date,
          entry.kind,
          entry.category,
          entry.title,
          entry.detail ?? '',
          entry.fix_note ?? '',
          isDeletedVal,
          entry.created_at ?? nowIso,
          m.mutation_id,
          m.date,
          m.version
        )
      );
    }

    statements.push(
      c.env.DB.prepare(
        `INSERT OR IGNORE INTO sync_mutations (mutation_id, date, applied_at)
         SELECT ?, ?, ?
         WHERE COALESCE((SELECT version FROM daily_logs WHERE date = ?), -1) = ?`
      ).bind(m.mutation_id, m.date, nowIso, m.date, m.version)
    );

    const batchResults = await c.env.DB.batch(statements);
    const seqRow = batchResults[1]?.results?.[0] as { last_seq?: number } | undefined;
    const assignedSeq = seqRow?.last_seq ?? 0;
    const dailyLogChanges = batchResults[3]?.meta?.changes ?? 0;
    const mutationChanges = batchResults[batchResults.length - 1]?.meta?.changes ?? 0;

    if (mutationChanges === 0 || dailyLogChanges === 0) {
      const latestLog = await c.env.DB.prepare(
        'SELECT sync_seq, version FROM daily_logs WHERE date = ?'
      )
        .bind(m.date)
        .first<{ sync_seq: number; version: number }>();

      const concurrentSeen = await c.env.DB.prepare(
        'SELECT mutation_id FROM sync_mutations WHERE mutation_id = ?'
      )
        .bind(m.mutation_id)
        .first<{ mutation_id: string }>();

      results.push({
        mutation_id: m.mutation_id,
        date: m.date,
        status: concurrentSeen ? 'duplicate' : 'conflict',
        sync_seq: latestLog?.sync_seq ?? assignedSeq,
        version: latestLog?.version ?? m.version,
      });
      continue;
    }

    results.push({
      mutation_id: m.mutation_id,
      date: m.date,
      status: 'applied',
      sync_seq: assignedSeq,
      version: m.version,
    });
  }

  return c.json({ results }, 200);
});

app.get('/v1/sync/pull', async (c) => {
  const rawCursor = c.req.query('cursor') ?? '0';
  const cursor = Number(rawCursor);
  if (!Number.isInteger(cursor) || cursor < 0) {
    return c.json({ error: 'Invalid cursor' }, 400);
  }

  const [logsRes, errorEntriesRes] = await Promise.all([
    c.env.DB.prepare(
      'SELECT * FROM daily_logs WHERE sync_seq > ? ORDER BY sync_seq ASC'
    )
      .bind(cursor)
      .all<DailyLogRow>(),
    c.env.DB.prepare(
      'SELECT * FROM error_entries WHERE sync_seq > ? ORDER BY sync_seq ASC, id ASC'
    )
      .bind(cursor)
      .all<ErrorEntryRow>(),
  ]);

  const logRows = logsRes.results ?? [];
  const errorEntryRows = errorEntriesRes.results ?? [];

  let maxSeq = cursor;
  const error_entries = errorEntryRows.map((row) => {
    if (row.sync_seq > maxSeq) maxSeq = row.sync_seq;
    return formatErrorEntryForPull(row);
  });

  if (logRows.length === 0) {
    return c.json({ cursor: maxSeq, logs: [], error_entries }, 200);
  }

  const itemsRes = await c.env.DB.prepare(
    'SELECT * FROM log_items WHERE date IN (SELECT date FROM daily_logs WHERE sync_seq > ?) ORDER BY item_key ASC'
  )
    .bind(cursor)
    .all<LogItemRow>();

  const extrasRes = await c.env.DB.prepare(
    'SELECT * FROM extras WHERE date IN (SELECT date FROM daily_logs WHERE sync_seq > ?) ORDER BY id ASC'
  )
    .bind(cursor)
    .all<ExtraRow>();

  const itemsByDate = new Map<string, ReturnType<typeof formatLogItemForPull>[]>();
  for (const row of itemsRes.results ?? []) {
    const list = itemsByDate.get(row.date) ?? [];
    list.push(formatLogItemForPull(row));
    itemsByDate.set(row.date, list);
  }

  const extrasByDate = new Map<string, ReturnType<typeof formatExtraForPull>[]>();
  for (const row of extrasRes.results ?? []) {
    const list = extrasByDate.get(row.date) ?? [];
    list.push(formatExtraForPull(row));
    extrasByDate.set(row.date, list);
  }

  const logs = logRows.map((row) => {
    if (row.sync_seq > maxSeq) maxSeq = row.sync_seq;
    return {
      date: row.date,
      sync_seq: row.sync_seq,
      version: row.version,
      day_type: row.day_type,
      schedule_tier: row.schedule_tier,
      day_mode: row.day_mode,
      active_lang: row.active_lang,
      energy: row.energy,
      note: row.note,
      items: itemsByDate.get(row.date) ?? [],
      extras: extrasByDate.get(row.date) ?? [],
    };
  });

  return c.json({ cursor: maxSeq, logs, error_entries }, 200);
});

app.get('/v1/export.jsonl', async (c) => {
  const [logsRes, summaryRes, itemsRes, extrasRes, mistakesRes] = await Promise.all([
    c.env.DB.prepare('SELECT * FROM daily_logs ORDER BY date ASC').all<DailyLogRow>(),
    c.env.DB.prepare('SELECT * FROM daily_summary_v ORDER BY date ASC').all<DailySummaryRow>(),
    c.env.DB.prepare('SELECT * FROM log_items ORDER BY date ASC, item_key ASC').all<LogItemRow>(),
    c.env.DB.prepare('SELECT * FROM extras WHERE is_deleted = 0 ORDER BY date ASC, id ASC').all<ExtraRow>(),
    c.env.DB.prepare(
      "SELECT * FROM error_entries WHERE kind = 'mistake' AND is_deleted = 0 ORDER BY date ASC, created_at ASC, id ASC"
    ).all<ErrorEntryRow>(),
  ]);

  const summaryByDate = new Map<string, DailySummaryRow>();
  for (const row of summaryRes.results ?? []) {
    summaryByDate.set(row.date, row);
  }

  const itemsByDate = new Map<string, ReturnType<typeof formatLogItemForExport>[]>();
  for (const row of itemsRes.results ?? []) {
    const list = itemsByDate.get(row.date) ?? [];
    list.push(formatLogItemForExport(row));
    itemsByDate.set(row.date, list);
  }

  const extrasByDate = new Map<string, ReturnType<typeof formatExtraForExport>[]>();
  for (const row of extrasRes.results ?? []) {
    const list = extrasByDate.get(row.date) ?? [];
    list.push(formatExtraForExport(row));
    extrasByDate.set(row.date, list);
  }

  const mistakesByDate = new Map<string, ReturnType<typeof formatMistakeForExport>[]>();
  for (const row of mistakesRes.results ?? []) {
    const list = mistakesByDate.get(row.date) ?? [];
    list.push(formatMistakeForExport(row));
    mistakesByDate.set(row.date, list);
  }

  const lines = (logsRes.results ?? []).map((log) => {
    const s = summaryByDate.get(log.date);
    return JSON.stringify({
      date: log.date,
      day_type: log.day_type,
      schedule_tier: log.schedule_tier,
      day_mode: log.day_mode,
      active_lang: log.active_lang,
      energy: log.energy,
      items: itemsByDate.get(log.date) ?? [],
      extras: extrasByDate.get(log.date) ?? [],
      mistakes: mistakesByDate.get(log.date) ?? [],
      summary: {
        lang_total_min: s?.lang_total_min ?? 0,
        anki_total_min: s?.anki_total_min ?? 0,
        anki_over_22m: Boolean(s?.anki_over_22m ?? 0),
        cbse_total_min: s?.cbse_total_min ?? 0,
        cbse_total_problems: s?.cbse_total_problems ?? 0,
        tech_total_min: s?.tech_total_min ?? 0,
      },
      note: log.note,
    });
  });

  const body = lines.length > 0 ? `${lines.join('\n')}\n` : '';
  return new Response(body, {
    status: 200,
    headers: {
      'Content-Type': 'application/x-ndjson; charset=utf-8',
    },
  });
});

app.post('/v1/mcp', async (c) => {
  let req: {
    jsonrpc?: string;
    id?: string | number | null;
    method?: string;
    params?: { name?: string; arguments?: { sql?: string } };
  };

  try {
    req = await c.req.json();
  } catch {
    return c.json(
      { jsonrpc: '2.0', id: null, error: { code: -32700, message: 'Parse error' } },
      400
    );
  }

  const id = req.id ?? null;

  if (req.method === 'initialize') {
    return c.json({
      jsonrpc: '2.0',
      id,
      result: {
        protocolVersion: '2024-11-05',
        capabilities: { tools: {} },
        serverInfo: { name: 'kenji-d1-mcp', version: '1.0.0' },
      },
    });
  }

  if (req.method === 'notifications/initialized') {
    return c.body(null, 204);
  }

  if (req.method === 'tools/list') {
    return c.json({
      jsonrpc: '2.0',
      id,
      result: {
        tools: [
          {
            name: 'query_kenji_sql',
            description:
              'Execute a read-only SELECT SQL query against K.E.N.J.I. D1 SQLite database (tables: daily_logs, log_items, extras, error_entries, daily_summary_v).',
            inputSchema: {
              type: 'object',
              properties: {
                sql: {
                  type: 'string',
                  description: 'Read-only SELECT SQL query',
                },
              },
              required: ['sql'],
            },
          },
        ],
      },
    });
  }

  if (req.method === 'tools/call') {
    const toolName = req.params?.name;
    if (toolName !== 'query_kenji_sql') {
      return c.json({
        jsonrpc: '2.0',
        id,
        error: { code: -32601, message: `Unknown tool: ${toolName}` },
      });
    }

    const rawSql = req.params?.arguments?.sql;
    if (typeof rawSql !== 'string') {
      return c.json({
        jsonrpc: '2.0',
        id,
        error: { code: -32602, message: 'Missing required string argument: sql' },
      });
    }

    const check = validateReadOnlySql(rawSql);
    if (!check.ok) {
      return c.json({
        jsonrpc: '2.0',
        id,
        error: { code: -32602, message: check.reason },
      });
    }

    try {
      const res = await c.env.DB.prepare(check.sql).all();
      return c.json({
        jsonrpc: '2.0',
        id,
        result: {
          content: [
            {
              type: 'text',
              text: JSON.stringify(res.results ?? [], null, 2),
            },
          ],
        },
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Query failed';
      return c.json({
        jsonrpc: '2.0',
        id,
        error: { code: -32000, message: msg },
      });
    }
  }

  return c.json({
    jsonrpc: '2.0',
    id,
    error: { code: -32601, message: `Method not found: ${req.method}` },
  });
});

export default app;
