import type { Context } from 'hono';
import type { SyncRecord } from '../contracts/sync';
import type { Env } from '../env';
import { ALL_ENTITY_TABLES, dbRowToPayload } from './mappers';

export async function handleSyncPull(c: Context<{ Bindings: Env }>): Promise<Response> {
  const sinceParam = c.req.query('sinceMs') ?? c.req.query('cursor') ?? '0';
  const limitParam = c.req.query('limit') ?? '200';

  const sinceMs = Number(sinceParam);
  const limit = Number(limitParam);

  if (!Number.isFinite(sinceMs) || sinceMs < 0 || !Number.isInteger(sinceMs)) {
    return c.json(
      { error: { code: 'INVALID_CURSOR', message: 'sinceMs/cursor must be a non-negative integer' } },
      400,
    );
  }

  if (!Number.isFinite(limit) || limit < 1 || limit > 500 || !Number.isInteger(limit)) {
    return c.json(
      { error: { code: 'INVALID_LIMIT', message: 'limit must be an integer between 1 and 500' } },
      400,
    );
  }

  const allChanges: SyncRecord[] = [];

  for (const spec of ALL_ENTITY_TABLES) {
    const query = `SELECT * FROM ${spec.tableName} WHERE updated_at_ms > ? ORDER BY updated_at_ms ASC LIMIT ?`;
    const result = await c.env.DB.prepare(query).bind(sinceMs, limit + 1).all<Record<string, unknown>>();
    const rows = result.results ?? [];
    for (const row of rows) {
      const payload = dbRowToPayload(spec.entityType, row);
      allChanges.push({
        entityType: spec.entityType,
        entityId: String(row[spec.idColumn]),
        updatedAtMs: Number(row.updated_at_ms),
        payloadJson: JSON.stringify(payload),
      });
    }
  }

  allChanges.sort((a, b) => a.updatedAtMs - b.updatedAtMs);

  const hasMore = allChanges.length > limit;
  const changes = hasMore ? allChanges.slice(0, limit) : allChanges;
  const nextCursor = changes.length > 0 ? changes[changes.length - 1].updatedAtMs : sinceMs;

  return c.json({
    changes,
    nextCursor,
    hasMore,
  });
}
