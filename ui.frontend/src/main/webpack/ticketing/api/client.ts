import { ApiError } from './types';

const TIMEOUT_MS = 30_000;

let csrfToken: string | null = null;

async function fetchCsrf(): Promise<string> {
  const endpoint = document.getElementById('ticket-app')?.dataset.csrfEndpoint
    ?? '/libs/granite/csrf/token.json';
  const res = await fetch(endpoint, { credentials: 'same-origin' });
  if (!res.ok) { throw new Error('Failed to fetch CSRF token'); }
  const json = await res.json();
  return json.token as string;
}

async function getCsrf(): Promise<string> {
  if (!csrfToken) { csrfToken = await fetchCsrf(); }
  return csrfToken;
}

function clearCsrf(): void {
  csrfToken = null;
}

async function parseError(res: Response): Promise<ApiError> {
  try {
    const body = await res.json();
    return {
      status: res.status,
      code: body.code ?? 'UNKNOWN_ERROR',
      message: body.message ?? res.statusText,
      fieldErrors: body.fieldErrors
    };
  } catch {
    return { status: res.status, code: 'UNKNOWN_ERROR', message: res.statusText };
  }
}

async function get<T>(url: string): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const res = await fetch(url, {
      credentials: 'same-origin',
      signal: controller.signal
    });
    if (!res.ok) { throw await parseError(res); }
    return res.json() as Promise<T>;
  } finally {
    clearTimeout(timer);
  }
}

async function doFetch(
  method: 'POST' | 'PUT',
  url: string,
  body: unknown,
  token: string,
  signal: AbortSignal
): Promise<Response> {
  return fetch(url, {
    method,
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/json',
      'CSRF-Token': token
    },
    body: JSON.stringify(body),
    signal
  });
}

/**
 * Performs a mutating HTTP request with automatic CSRF token refresh.
 *
 * AEM can return 403 or 409 when the CSRF token is missing or has expired.
 * We distinguish infrastructure failures (HTML body) from domain errors (JSON
 * body with our `code` field) and retry once with a fresh token when needed.
 */
async function mutate<T>(method: 'POST' | 'PUT', url: string, body: unknown): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const token = await getCsrf();
    const res = await doFetch(method, url, body, token, controller.signal);

    if ((res.status === 403 || res.status === 409) && !controller.signal.aborted) {
      // Clone so we can read the body without consuming the original.
      const cloned = res.clone();
      let isDomainError = false;
      try {
        const errBody = await cloned.json();
        // Our domain errors always carry a `code` string (e.g. TICKET_VERSION_CONFLICT).
        isDomainError = typeof errBody?.code === 'string';
        if (isDomainError) {
          throw {
            status: res.status,
            code: errBody.code,
            message: errBody.message ?? res.statusText,
            fieldErrors: errBody.fieldErrors
          } as ApiError;
        }
      } catch (e) {
        if ((e as ApiError).code) { throw e; }
        // Body was not JSON (HTML error page) — fall through to CSRF refresh.
      }
      // Infrastructure-level rejection: refresh token and retry once.
      clearCsrf();
      const freshToken = await getCsrf();
      const retry = await doFetch(method, url, body, freshToken, controller.signal);
      if (!retry.ok) { throw await parseError(retry); }
      return retry.json() as Promise<T>;
    }

    if (!res.ok) { throw await parseError(res); }
    return res.json() as Promise<T>;
  } finally {
    clearTimeout(timer);
  }
}

export { get, mutate };
