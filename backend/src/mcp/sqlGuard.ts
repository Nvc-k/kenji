export const ALLOWED_TABLES = new Set([
  'daily_state',
  'study_sessions',
  'cbse_subjects',
  'cbse_chapters',
  'mock_exams',
  'error_entries',
  'anki_daily_snapshots',
  'lang_config',
  'lang_block_completions',
  'deadlines',
  'schedule_blocks',
  'daily_summary_v',
]);

const FORBIDDEN_KEYWORDS = new Set([
  'UNION',
  'INSERT',
  'UPDATE',
  'DELETE',
  'DROP',
  'ALTER',
  'CREATE',
  'REPLACE',
  'ATTACH',
  'DETACH',
  'PRAGMA',
  'VACUUM',
  'REINDEX',
  'BEGIN',
  'COMMIT',
  'ROLLBACK',
  'SAVEPOINT',
  'RELEASE',
  'TRIGGER',
  'INDEX',
  'VIEW',
  'INTO',
]);

const MAX_LIMIT = 200;

export type SqlGuardResult =
  | { ok: true; sql: string }
  | { ok: false; code: string; message: string };

/**
 * Strips `--` line comments and `/* ... *\/` block comments outside string literals.
 * Replaces comments with a single space so adjacent tokens never merge.
 */
export function stripSqlComments(raw: string): string {
  let out = '';
  let i = 0;
  const n = raw.length;

  while (i < n) {
    const ch = raw[i];

    // Single-quoted string literal (handle '' escape)
    if (ch === "'") {
      out += ch;
      i++;
      while (i < n) {
        out += raw[i];
        if (raw[i] === "'") {
          if (i + 1 < n && raw[i + 1] === "'") {
            out += raw[i + 1];
            i += 2;
            continue;
          }
          i++;
          break;
        }
        i++;
      }
      continue;
    }

    // Double-quoted identifier
    if (ch === '"') {
      out += ch;
      i++;
      while (i < n) {
        out += raw[i];
        if (raw[i] === '"') {
          if (i + 1 < n && raw[i + 1] === '"') {
            out += raw[i + 1];
            i += 2;
            continue;
          }
          i++;
          break;
        }
        i++;
      }
      continue;
    }

    // Line comment --
    if (ch === '-' && i + 1 < n && raw[i + 1] === '-') {
      i += 2;
      while (i < n && raw[i] !== '\n') i++;
      out += ' ';
      continue;
    }

    // Block comment /* ... */
    if (ch === '/' && i + 1 < n && raw[i + 1] === '*') {
      i += 2;
      while (i < n && !(raw[i] === '*' && i + 1 < n && raw[i + 1] === '/')) {
        i++;
      }
      if (i < n) i += 2;
      out += ' ';
      continue;
    }

    out += ch;
    i++;
  }

  return out;
}

/**
 * Tokenizes SQL outside string literals into words, symbols, and semicolons.
 * String literals are emitted as `{ type: 'STRING', value }` so their contents
 * are never inspected as keywords or table names.
 */
interface Token {
  type: 'WORD' | 'NUMBER' | 'STRING' | 'IDENT' | 'SYMBOL';
  value: string;
}

function tokenizeSql(sql: string): Token[] {
  const tokens: Token[] = [];
  let i = 0;
  const n = sql.length;

  while (i < n) {
    const ch = sql[i];
    if (/\s/.test(ch)) {
      i++;
      continue;
    }

    if (ch === "'") {
      let val = '';
      i++;
      while (i < n) {
        if (sql[i] === "'") {
          if (i + 1 < n && sql[i + 1] === "'") {
            val += "'";
            i += 2;
            continue;
          }
          i++;
          break;
        }
        val += sql[i];
        i++;
      }
      tokens.push({ type: 'STRING', value: val });
      continue;
    }

    if (ch === '"' || ch === '`' || ch === '[') {
      const closeChar = ch === '[' ? ']' : ch;
      let val = '';
      i++;
      while (i < n && sql[i] !== closeChar) {
        val += sql[i];
        i++;
      }
      if (i < n) i++;
      tokens.push({ type: 'IDENT', value: val });
      continue;
    }

    if (/[0-9]/.test(ch)) {
      let num = '';
      while (i < n && /[0-9.]/.test(sql[i])) {
        num += sql[i];
        i++;
      }
      tokens.push({ type: 'NUMBER', value: num });
      continue;
    }

    if (/[A-Za-z_]/.test(ch)) {
      let word = '';
      while (i < n && /[A-Za-z0-9_]/.test(sql[i])) {
        word += sql[i];
        i++;
      }
      tokens.push({ type: 'WORD', value: word });
      continue;
    }

    tokens.push({ type: 'SYMBOL', value: ch });
    i++;
  }

  return tokens;
}

/**
 * Validates and sanitizes a read-only SQL query for MCP `query_kenji_sql`.
 * - Strips comments before tokenizing
 * - Allows only a single SELECT (or WITH ... SELECT) statement
 * - Blocks UNION, sqlite_* tables/functions, DDL/DML, and non-allowlisted tables
 * - Enforces LIMIT <= 200 (rejects LIMIT > 200 or missing LIMIT if unparseable; wraps or appends LIMIT 200 when missing)
 */
export function validateAndSanitizeSql(rawSql: string): SqlGuardResult {
  if (typeof rawSql !== 'string' || rawSql.trim().length === 0) {
    return { ok: false, code: 'EMPTY_SQL', message: 'SQL query must not be empty' };
  }

  const stripped = stripSqlComments(rawSql).trim();
  if (!stripped) {
    return { ok: false, code: 'EMPTY_SQL', message: 'SQL query contains only comments' };
  }

  const tokens = tokenizeSql(stripped);
  if (tokens.length === 0) {
    return { ok: false, code: 'EMPTY_SQL', message: 'SQL query is empty' };
  }

  // Allow at most one trailing semicolon; reject any interior semicolons
  const cleanTokens = [...tokens];
  if (cleanTokens[cleanTokens.length - 1].type === 'SYMBOL' && cleanTokens[cleanTokens.length - 1].value === ';') {
    cleanTokens.pop();
  }
  if (cleanTokens.length === 0) {
    return { ok: false, code: 'EMPTY_SQL', message: 'SQL query is empty' };
  }
  for (const t of cleanTokens) {
    if (t.type === 'SYMBOL' && t.value === ';') {
      return {
        ok: false,
        code: 'MULTIPLE_STATEMENTS',
        message: 'Multiple SQL statements are not allowed',
      };
    }
  }

  // Must start with SELECT or WITH
  const firstWord = cleanTokens[0].type === 'WORD' ? cleanTokens[0].value.toUpperCase() : '';
  if (firstWord !== 'SELECT' && firstWord !== 'WITH') {
    return {
      ok: false,
      code: 'ONLY_SELECT_ALLOWED',
      message: 'Only single SELECT (or WITH ... SELECT) queries are allowed',
    };
  }

  // Check forbidden keywords & sqlite_* identifiers
  for (const t of cleanTokens) {
    if (t.type === 'WORD' || t.type === 'IDENT') {
      const upper = t.value.toUpperCase();
      if (t.type === 'WORD' && FORBIDDEN_KEYWORDS.has(upper)) {
        return {
          ok: false,
          code: 'FORBIDDEN_KEYWORD',
          message: `Forbidden SQL keyword: ${upper}`,
        };
      }
      if (upper.startsWith('SQLITE_')) {
        return {
          ok: false,
          code: 'FORBIDDEN_SYSTEM_TABLE',
          message: `Access to SQLite system object "${t.value}" is forbidden`,
        };
      }
    }
  }

  // Collect CTE names declared in WITH clause so they are allowed in FROM/JOIN
  const cteNames = new Set<string>();
  if (firstWord === 'WITH') {
    let depth = 0;
    for (let i = 1; i < cleanTokens.length; i++) {
      const tok = cleanTokens[i];
      if (tok.type === 'SYMBOL' && tok.value === '(') depth++;
      else if (tok.type === 'SYMBOL' && tok.value === ')') depth--;
      else if (
        depth === 0 &&
        (tok.type === 'WORD' || tok.type === 'IDENT') &&
        i + 1 < cleanTokens.length &&
        cleanTokens[i + 1].type === 'WORD' &&
        cleanTokens[i + 1].value.toUpperCase() === 'AS'
      ) {
        cteNames.add(tok.value.toLowerCase());
      }
    }
  }

  // Validate all table references after FROM or JOIN
  for (let i = 0; i < cleanTokens.length; i++) {
    const tok = cleanTokens[i];
    if (tok.type !== 'WORD') continue;
    const upper = tok.value.toUpperCase();
    if (upper === 'FROM' || upper === 'JOIN') {
      const next = cleanTokens[i + 1];
      if (!next) {
        return { ok: false, code: 'INVALID_SYNTAX', message: `Expected table name after ${upper}` };
      }
      // Subquery: FROM (SELECT ...)
      if (next.type === 'SYMBOL' && next.value === '(') {
        continue;
      }
      if (next.type !== 'WORD' && next.type !== 'IDENT') {
        return { ok: false, code: 'INVALID_TABLE', message: `Invalid table reference after ${upper}` };
      }
      const tableName = next.value.toLowerCase();
      if (!ALLOWED_TABLES.has(tableName) && !cteNames.has(tableName)) {
        return {
          ok: false,
          code: 'TABLE_NOT_ALLOWED',
          message: `Table "${next.value}" is not in the Kenji v2 allowlist`,
        };
      }
    }
  }

  // Check top-level LIMIT (depth === 0)
  let depth = 0;
  let hasTopLevelLimit = false;
  for (let i = 0; i < cleanTokens.length; i++) {
    const tok = cleanTokens[i];
    if (tok.type === 'SYMBOL' && tok.value === '(') depth++;
    else if (tok.type === 'SYMBOL' && tok.value === ')') depth--;
    else if (depth === 0 && tok.type === 'WORD' && tok.value.toUpperCase() === 'LIMIT') {
      hasTopLevelLimit = true;
      const limitValTok = cleanTokens[i + 1];
      if (!limitValTok || limitValTok.type !== 'NUMBER') {
        return {
          ok: false,
          code: 'INVALID_LIMIT',
          message: 'LIMIT must be a positive integer <= 200',
        };
      }
      const limitVal = Number(limitValTok.value);
      if (!Number.isInteger(limitVal) || limitVal < 1 || limitVal > MAX_LIMIT) {
        return {
          ok: false,
          code: 'LIMIT_EXCEEDED',
          message: `LIMIT must be between 1 and ${MAX_LIMIT}`,
        };
      }
    }
  }

  // Strip trailing semicolon from stripped SQL before wrapping or returning
  const sqlWithoutSemi = stripped.replace(/;\s*$/, '').trim();
  const finalSql = hasTopLevelLimit
    ? sqlWithoutSemi
    : `SELECT * FROM (${sqlWithoutSemi}) LIMIT ${MAX_LIMIT}`;

  return { ok: true, sql: finalSql };
}
