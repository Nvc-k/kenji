import type { Context } from 'hono';
import type { Env } from '../env';
import { getSummaryForDate, todayIstDate } from '../summary';
import { validateAndSanitizeSql } from './sqlGuard';

interface JsonRpcRequest {
  jsonrpc: '2.0';
  id?: string | number | null;
  method: string;
  params?: Record<string, unknown>;
}

const TOOLS = [
  {
    name: 'get_kenji_summary',
    description: 'Get IST-day study, Anki, Pen>Screen deficit, and due error count summary for a date.',
    inputSchema: {
      type: 'object',
      properties: {
        date: { type: 'string', description: 'Optional IST date YYYY-MM-DD (defaults to today IST)' },
      },
    },
  },
  {
    name: 'query_kenji_sql',
    description: 'Run a read-only SELECT query against Kenji v2 D1 tables (LIMIT <= 200 enforced).',
    inputSchema: {
      type: 'object',
      required: ['sql'],
      properties: {
        sql: { type: 'string', description: 'Single SELECT query on allowlisted Kenji v2 tables' },
      },
    },
  },
];

export async function handleMcp(c: Context<{ Bindings: Env }>): Promise<Response> {
  let req: JsonRpcRequest;
  try {
    req = await c.req.json<JsonRpcRequest>();
  } catch {
    return c.json(
      { jsonrpc: '2.0', id: null, error: { code: -32700, message: 'Parse error' } },
      400,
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
        serverInfo: { name: 'kenji-v2-mcp', version: '2.0.0' },
      },
    });
  }

  if (req.method === 'tools/list') {
    return c.json({
      jsonrpc: '2.0',
      id,
      result: { tools: TOOLS },
    });
  }

  if (req.method === 'tools/call') {
    const params = req.params ?? {};
    const toolName = typeof params.name === 'string' ? params.name : '';
    const args = (params.arguments ?? {}) as Record<string, unknown>;

    if (toolName === 'get_kenji_summary') {
      const date = typeof args.date === 'string' ? args.date : todayIstDate();
      if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
        return c.json({
          jsonrpc: '2.0',
          id,
          result: {
            isError: true,
            content: [{ type: 'text', text: 'Invalid date format; expected YYYY-MM-DD' }],
          },
        });
      }
      const summary = await getSummaryForDate(c.env.DB, date);
      return c.json({
        jsonrpc: '2.0',
        id,
        result: {
          content: [{ type: 'text', text: JSON.stringify(summary) }],
        },
      });
    }

    if (toolName === 'query_kenji_sql') {
      const rawSql = typeof args.sql === 'string' ? args.sql : '';
      const guard = validateAndSanitizeSql(rawSql);
      if (!guard.ok) {
        return c.json({
          jsonrpc: '2.0',
          id,
          result: {
            isError: true,
            content: [{ type: 'text', text: `${guard.code}: ${guard.message}` }],
          },
        });
      }

      const queryResult = await c.env.DB.prepare(guard.sql).all<Record<string, unknown>>();
      return c.json({
        jsonrpc: '2.0',
        id,
        result: {
          content: [{ type: 'text', text: JSON.stringify(queryResult.results ?? []) }],
        },
      });
    }

    return c.json({
      jsonrpc: '2.0',
      id,
      error: { code: -32601, message: `Unknown tool: ${toolName}` },
    });
  }

  return c.json({
    jsonrpc: '2.0',
    id,
    error: { code: -32601, message: `Method not found: ${req.method}` },
  });
}
