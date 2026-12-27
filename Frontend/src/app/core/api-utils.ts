import { HttpErrorResponse } from '@angular/common/http';

export function formatError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Impossible de contacter le serveur (API Gateway :8088 ou proxy). Vérifiez que les conteneurs backend sont démarrés.';
    }
    const body = err.error;
    if (typeof body === 'string' && body.trim()) {
      return `HTTP ${err.status} — ${body}`;
    }
    if (body && typeof body === 'object') {
      const msg =
        body.message ||
        body.error_description ||
        body.erreur ||
        body.error ||
        JSON.stringify(body);
      const details = body.details
        ? ` | ${Array.isArray(body.details) ? body.details.join(', ') : JSON.stringify(body.details)}`
        : '';
      return `HTTP ${err.status} — ${msg}${details}`;
    }
    return `HTTP ${err.status} — ${err.statusText || err.message}`;
  }
  return err instanceof Error ? err.message : String(err);
}

export function cleanObject<T extends Record<string, unknown>>(obj: T): Partial<T> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== '' && v !== null && v !== undefined) {
      out[k] = v;
    }
  }
  return out as Partial<T>;
}

export function prettyJson(val: unknown): string {
  try {
    return JSON.stringify(val, null, 2);
  } catch {
    return String(val);
  }
}
