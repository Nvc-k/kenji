import { Hono } from 'hono';
import { bearerAuth } from './auth';
import type { Env } from './env';
import { handleMcp } from './mcp/handler';
import { handleExportJsonl, handleSummary, todayIstDate } from './summary';
import { handleSyncPull } from './sync/pull';
import { handleSyncPush } from './sync/push';

const app = new Hono<{ Bindings: Env }>();

app.get('/v1/health', async (c) => {
  let dbOk = false;
  try {
    await c.env.DB.prepare('SELECT 1 AS ok').first();
    dbOk = true;
  } catch {
    dbOk = false;
  }

  return c.json({
    ok: dbOk,
    version: '2.0.0',
    dbOk,
    serverTimeIst: todayIstDate(),
  });
});

app.use('/v1/sync/*', bearerAuth);
app.use('/v1/summary', bearerAuth);
app.use('/v1/export.jsonl', bearerAuth);
app.use('/v1/mcp', bearerAuth);

app.post('/v1/sync/push', handleSyncPush);
app.get('/v1/sync/pull', handleSyncPull);
app.get('/v1/summary', handleSummary);
app.get('/v1/export.jsonl', handleExportJsonl);
app.post('/v1/mcp', handleMcp);

app.onError((err, c) => {
  return c.json(
    {
      error: {
        code: 'INTERNAL_ERROR',
        message: err instanceof Error ? err.message : 'Unexpected server error',
      },
    },
    500,
  );
});

export type { Env };
export default app;
