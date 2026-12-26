import type { Context } from 'hono';
import type { Env } from './env';
import { ALL_ENTITY_TABLES } from './sync/mappers';

const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

export function todayIstDate(now = new Date()): string {
  const istMs = now.getTime() + 330 * 60 * 1000;
  return new Date(istMs).toISOString().slice(0, 10);
}

export interface DailySummaryResult {
  date: string;
  dayMode: string;
  cbseSec: number;
  videoSec: number;
  solveSec: number;
  penDeficitSec: number;
  langSec: number;
  ankiSec: number;
  errorsDueCount: number;
}

export async function getSummaryForDate(db: D1Database, date: string): Promise<DailySummaryResult> {
  const dailyRow = await db
    .prepare('SELECT day_mode FROM daily_state WHERE date = ?')
    .bind(date)
    .first<{ day_mode: string }>();

  const sessionAgg = await db
    .prepare(
      `SELECT
         COALESCE(SUM(CASE WHEN pillar = 'CBSE' THEN duration_sec ELSE 0 END), 0) AS cbse_sec,
         COALESCE(SUM(CASE WHEN pillar = 'CBSE' AND mode = 'VIDEO' THEN duration_sec ELSE 0 END), 0) AS video_sec,
         COALESCE(SUM(CASE WHEN pillar = 'CBSE' AND mode = 'SOLVE' THEN duration_sec ELSE 0 END), 0) AS solve_sec,
         COALESCE(SUM(CASE WHEN pillar = 'LANGUAGE' THEN duration_sec ELSE 0 END), 0) AS lang_sec
       FROM study_sessions
       WHERE date = ? AND deleted_at_ms IS NULL`,
    )
    .bind(date)
    .first<{ cbse_sec: number; video_sec: number; solve_sec: number; lang_sec: number }>();

  const ankiAgg = await db
    .prepare('SELECT COALESCE(SUM(duration_sec), 0) AS anki_sec FROM anki_daily_snapshots WHERE date = ?')
    .bind(date)
    .first<{ anki_sec: number }>();

  const errorsDue = await db
    .prepare(
      `SELECT COUNT(*) AS cnt
       FROM error_entries
       WHERE status = 'PENDING_RESOLVE' AND due_resolve_at <= ?`,
    )
    .bind(date)
    .first<{ cnt: number }>();

  const videoSec = Number(sessionAgg?.video_sec ?? 0);
  const solveSec = Number(sessionAgg?.solve_sec ?? 0);

  return {
    date,
    dayMode: dailyRow?.day_mode ?? 'NORMAL',
    cbseSec: Number(sessionAgg?.cbse_sec ?? 0),
    videoSec,
    solveSec,
    penDeficitSec: Math.max(0, videoSec * 2 - solveSec),
    langSec: Number(sessionAgg?.lang_sec ?? 0),
    ankiSec: Number(ankiAgg?.anki_sec ?? 0),
    errorsDueCount: Number(errorsDue?.cnt ?? 0),
  };
}

export async function handleSummary(c: Context<{ Bindings: Env }>): Promise<Response> {
  const date = c.req.query('date') ?? todayIstDate();
  if (!ISO_DATE_RE.test(date)) {
    return c.json(
      { error: { code: 'INVALID_DATE', message: 'date must be YYYY-MM-DD (IST)' } },
      400,
    );
  }

  const summary = await getSummaryForDate(c.env.DB, date);
  return c.json(summary, 200);
}

export async function handleExportJsonl(c: Context<{ Bindings: Env }>): Promise<Response> {
  const lines: string[] = [];

  for (const spec of ALL_ENTITY_TABLES) {
    const result = await c.env.DB.prepare(`SELECT * FROM ${spec.tableName}`).all<Record<string, unknown>>();
    for (const row of result.results ?? []) {
      lines.push(JSON.stringify({ table: spec.tableName, row }));
    }
  }

  const body = lines.length > 0 ? `${lines.join('\n')}\n` : '';
  return new Response(body, {
    status: 200,
    headers: {
      'Content-Type': 'application/x-ndjson; charset=utf-8',
      'Content-Disposition': 'attachment; filename="kenji-v2-export.jsonl"',
    },
  });
}
