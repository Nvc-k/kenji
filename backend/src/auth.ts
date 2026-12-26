import type { Context, Next } from 'hono';
import type { Env } from './env';

/**
 * Constant-time SHA-256 digest comparison so token length is never leaked.
 */
async function timingSafeTokenEqual(a: string, b: string): Promise<boolean> {
  const encoder = new TextEncoder();
  const [hashA, hashB] = await Promise.all([
    crypto.subtle.digest('SHA-256', encoder.encode(a)),
    crypto.subtle.digest('SHA-256', encoder.encode(b)),
  ]);
  const bytesA = new Uint8Array(hashA);
  const bytesB = new Uint8Array(hashB);
  if (bytesA.byteLength !== bytesB.byteLength) return false;
  let diff = 0;
  for (let i = 0; i < bytesA.byteLength; i++) {
    diff |= bytesA[i] ^ bytesB[i];
  }
  return diff === 0;
}

/**
 * Bearer token middleware for all protected /v1/* routes.
 * Checks KENJI_SYNC_TOKEN (or fallback KENJI_API_KEY) with constant-time comparison.
 */
export async function bearerAuth(
  c: Context<{ Bindings: Env }>,
  next: Next,
): Promise<Response | void> {
  const expectedToken = c.env.KENJI_SYNC_TOKEN || c.env.KENJI_API_KEY;
  if (!expectedToken) {
    return c.json(
      {
        error: {
          code: 'SERVER_MISCONFIGURED',
          message: 'Sync token is not configured on server',
        },
      },
      500,
    );
  }

  const authHeader = c.req.header('Authorization');
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return c.json(
      {
        error: {
          code: 'UNAUTHORIZED',
          message: 'Missing or malformed Authorization Bearer header',
        },
      },
      401,
    );
  }

  const providedToken = authHeader.slice('Bearer '.length);
  if (!providedToken || !(await timingSafeTokenEqual(providedToken, expectedToken))) {
    return c.json(
      {
        error: {
          code: 'UNAUTHORIZED',
          message: 'Invalid bearer token',
        },
      },
      401,
    );
  }

  await next();
}
