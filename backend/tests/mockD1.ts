import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { resolve } from 'node:path';

interface SqliteSyncInstance {
  exec(sql: string): void;
  prepare(sql: string): {
    get(...params: unknown[]): unknown;
    all(...params: unknown[]): unknown[];
    run(...params: unknown[]): { changes: number | bigint; lastInsertRowid: number | bigint };
  };
}

const require = createRequire(import.meta.url);
const { DatabaseSync } = require('node:sqlite') as {
  DatabaseSync: new (path: string) => SqliteSyncInstance;
};

interface BoundStatement {
  sql: string;
  params: unknown[];
}

export class SqliteD1Database {
  private db: SqliteSyncInstance;
  public failNextStatementOnMatch: string | null = null;

  constructor() {
    this.db = new DatabaseSync(':memory:');
    const migration0001 = readFileSync(
      resolve(process.cwd(), 'migrations/0001_init.sql'),
      'utf-8',
    );
    const migration0002 = readFileSync(
      resolve(process.cwd(), 'migrations/0002_today_v2_telemetry.sql'),
      'utf-8',
    );
    const migration0003 = readFileSync(
      resolve(process.cwd(), 'migrations/0003_log_timing_telemetry.sql'),
      'utf-8',
    );
    this.db.exec(migration0001);
    this.db.exec(migration0002);
    this.db.exec(migration0003);
  }

  prepare(sql: string): D1PreparedStatement {
    return this.createStatement(sql, []);
  }

  private createStatement(sql: string, params: unknown[]): D1PreparedStatement {
    const self = this;
    const stmt: D1PreparedStatement = {
      bind(...values: unknown[]) {
        return self.createStatement(sql, values);
      },
      async first<T = unknown>(colName?: string): Promise<T | null> {
        const prepared = self.db.prepare(sql);
        const row = prepared.get(...(params as never[])) as Record<string, unknown> | undefined;
        if (!row) return null;
        if (colName) return (row[colName] as T) ?? null;
        return row as T;
      },
      async all<T = unknown>(): Promise<D1Result<T>> {
        const prepared = self.db.prepare(sql);
        const rows = prepared.all(...(params as never[])) as T[];
        return {
          results: rows,
          success: true,
          meta: {
            duration: 0,
            size_after: 0,
            rows_read: rows.length,
            rows_written: 0,
            last_row_id: 0,
            changed_db: false,
            changes: 0,
          },
        };
      },
      async run<T = unknown>(): Promise<D1Result<T>> {
        if (self.failNextStatementOnMatch && sql.includes(self.failNextStatementOnMatch)) {
          self.failNextStatementOnMatch = null;
          throw new Error('Injected D1 statement failure');
        }
        const prepared = self.db.prepare(sql);
        const info = prepared.run(...(params as never[]));
        return {
          results: [],
          success: true,
          meta: {
            duration: 0,
            size_after: 0,
            rows_read: 0,
            rows_written: Number(info.changes),
            last_row_id: Number(info.lastInsertRowid),
            changed_db: Number(info.changes) > 0,
            changes: Number(info.changes),
          },
        };
      },
      raw: (async (options?: { columnNames?: boolean }) => {
        const prepared = self.db.prepare(sql);
        const rows = prepared.all(...(params as never[])) as Record<string, unknown>[];
        if (options?.columnNames) {
          const cols = rows.length > 0 ? Object.keys(rows[0]) : [];
          return [cols, ...rows.map((r) => Object.values(r))];
        }
        return rows.map((r) => Object.values(r));
      }) as D1PreparedStatement['raw'],
    };
    // Attach internal metadata for batch()
    (stmt as unknown as { __bound: BoundStatement }).__bound = { sql, params };
    return stmt;
  }

  async batch<T = unknown>(statements: D1PreparedStatement[]): Promise<D1Result<T>[]> {
    this.db.exec('BEGIN IMMEDIATE');
    try {
      const results: D1Result<T>[] = [];
      for (const s of statements) {
        results.push(await s.run<T>());
      }
      this.db.exec('COMMIT');
      return results;
    } catch (err) {
      this.db.exec('ROLLBACK');
      throw err;
    }
  }

  async exec(query: string): Promise<D1ExecResult> {
    this.db.exec(query);
    return { count: 1, duration: 0 };
  }

  async dump(): Promise<ArrayBuffer> {
    return new ArrayBuffer(0);
  }

  withSession(): D1DatabaseSession {
    throw new Error('withSession not implemented in mock');
  }
}

export function createTestEnv(db = new SqliteD1Database()) {
  return {
    db,
    env: {
      DB: db as unknown as D1Database,
      KENJI_SYNC_TOKEN: 'test-secret-token-12345',
    },
  };
}
