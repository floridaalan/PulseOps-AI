const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

let accessToken = null;
let refreshPromise = null;
const sessionClearedListeners = new Set();

export class ApiProblemError extends Error {
  constructor(problem, status) {
    super(problem?.detail || problem?.title || `API request failed (${status})`);
    this.name = 'ApiProblemError';
    this.status = status;
    this.type = problem?.type;
    this.title = problem?.title;
    this.detail = problem?.detail;
    this.instance = problem?.instance;
    this.timestamp = problem?.timestamp;
    this.errors = problem?.errors || {};
  }
}

export function setAccessToken(token) {
  accessToken = token || null;
}

export function getAccessToken() {
  return accessToken;
}

export function clearSession() {
  accessToken = null;
  sessionClearedListeners.forEach((listener) => listener());
}

export function subscribeSessionCleared(listener) {
  sessionClearedListeners.add(listener);
  return () => sessionClearedListeners.delete(listener);
}

const PUBLIC_REFRESH_EXCLUDED_PATHS = new Set([
  '/system/status',
  '/setup/admin',
  '/auth/login',
  '/auth/register',
  '/auth/refresh',
  '/auth/logout',
]);

function shouldAttemptRefresh(path) {
  return !PUBLIC_REFRESH_EXCLUDED_PATHS.has(path);
}

async function parseResponse(response) {
  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json') || contentType.includes('application/problem+json')) {
    return response.json();
  }

  const text = await response.text();
  return text ? { detail: text } : null;
}

async function buildProblemError(response) {
  const payload = await parseResponse(response);
  return new ApiProblemError(payload && typeof payload === 'object' ? payload : null, response.status);
}

export async function refreshSession() {
  if (refreshPromise) {
    return refreshPromise;
  }

  refreshPromise = (async () => {
    const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      credentials: 'include',
      headers: {
        'Content-Type': 'application/json',
      },
    });

    if (!response.ok) {
      clearSession();
      throw await buildProblemError(response);
    }

    const result = await parseResponse(response);
    setAccessToken(result.accessToken);
    return result;
  })();

  try {
    return await refreshPromise;
  } finally {
    refreshPromise = null;
  }
}

async function request(path, options = {}, allowRefresh = true) {
  const { skipAuthRefresh, ...fetchOptions } = options;
  const headers = new Headers(fetchOptions.headers || {});
  if (!headers.has('Content-Type') && fetchOptions.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...fetchOptions,
    headers,
    credentials: 'include',
  });

  if (response.ok) {
    return parseResponse(response);
  }

  if (
    response.status === 401 &&
    allowRefresh &&
    skipAuthRefresh !== true &&
    shouldAttemptRefresh(path)
  ) {
    await refreshSession();
    return request(path, options, false);
  }

  if (response.status === 401 && !allowRefresh) {
    clearSession();
  }

  throw await buildProblemError(response);
}

export function apiFetch(path, options = {}) {
  return request(path, options, true);
}
