import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  ApiProblemError,
  apiFetch,
  clearSession,
  getAccessToken,
  refreshSession,
  setAccessToken,
  subscribeSessionCleared,
} from './apiClient';

function jsonResponse(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('apiClient', () => {
  beforeEach(() => {
    clearSession();
  });

  afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
  });

  it('attaches the access token as a bearer header', async () => {
    setAccessToken('access-token');
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ ok: true }));
    vi.stubGlobal('fetch', fetchMock);

    await apiFetch('/workspace');

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/workspace',
      expect.objectContaining({
        credentials: 'include',
        headers: expect.any(Headers),
      }),
    );
    expect(fetchMock.mock.calls[0][1].headers.get('Authorization')).toBe('Bearer access-token');
  });

  it('deduplicates concurrent refresh requests', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ accessToken: 'rotated-token' }));
    vi.stubGlobal('fetch', fetchMock);

    const [first, second] = await Promise.all([refreshSession(), refreshSession()]);

    expect(first.accessToken).toBe('rotated-token');
    expect(second.accessToken).toBe('rotated-token');
    expect(getAccessToken()).toBe('rotated-token');
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('refreshes once after a protected 401 and retries the original request', async () => {
    setAccessToken('expired-token');
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ title: 'Unauthorized' }, 401))
      .mockResolvedValueOnce(jsonResponse({ accessToken: 'fresh-token' }))
      .mockResolvedValueOnce(jsonResponse({ ok: true }));
    vi.stubGlobal('fetch', fetchMock);

    const result = await apiFetch('/workspace');

    expect(result).toEqual({ ok: true });
    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect(fetchMock.mock.calls[2][1].headers.get('Authorization')).toBe('Bearer fresh-token');
  });

  it('clears the session when the retried request is still unauthorized', async () => {
    setAccessToken('expired-token');
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ title: 'Unauthorized' }, 401))
      .mockResolvedValueOnce(jsonResponse({ accessToken: 'fresh-token' }))
      .mockResolvedValueOnce(jsonResponse({ title: 'Unauthorized' }, 401));
    const sessionCleared = vi.fn();
    const unsubscribe = subscribeSessionCleared(sessionCleared);
    vi.stubGlobal('fetch', fetchMock);

    await expect(apiFetch('/workspace')).rejects.toBeInstanceOf(ApiProblemError);

    expect(getAccessToken()).toBeNull();
    expect(sessionCleared).toHaveBeenCalledOnce();
    unsubscribe();
  });

  it('does not refresh public authentication endpoints after 401', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      title: 'Authentication Failed',
      detail: 'Invalid authentication credentials.',
    }, 401));
    vi.stubGlobal('fetch', fetchMock);

    await expect(apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email: 'user@pulseops.io', password: 'password' }),
    })).rejects.toBeInstanceOf(ApiProblemError);

    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('parses validation field errors into ApiProblemError', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({
      title: 'Validation Failed',
      detail: 'One or more request fields failed validation.',
      errors: { password: 'Password must be between 12 and 128 characters.' },
    }, 400)));

    try {
      await apiFetch('/setup/admin', { method: 'POST', body: '{}' });
    } catch (error) {
      expect(error).toBeInstanceOf(ApiProblemError);
      expect(error.status).toBe(400);
      expect(error.errors.password).toContain('12');
      return;
    }

    throw new Error('Expected ApiProblemError');
  });
});
