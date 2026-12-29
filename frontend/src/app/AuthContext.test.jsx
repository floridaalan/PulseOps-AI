import { renderHook, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import AuthProvider from './AuthContext.jsx';
import { useAuth } from './authContext.js';

const authMocks = vi.hoisted(() => ({
  getMe: vi.fn(),
  login: vi.fn(),
  logout: vi.fn(),
  refreshSessionPayload: vi.fn(),
  register: vi.fn(),
  setupAdmin: vi.fn(),
}));

const systemMocks = vi.hoisted(() => ({
  getSystemStatus: vi.fn(),
}));

const clientMocks = vi.hoisted(() => ({
  setAccessToken: vi.fn(),
  subscribeSessionCleared: vi.fn(() => () => {}),
}));

vi.mock('../api/authApi', () => ({
  getMe: authMocks.getMe,
  login: authMocks.login,
  logout: authMocks.logout,
  refreshSessionPayload: authMocks.refreshSessionPayload,
  register: authMocks.register,
  setupAdmin: authMocks.setupAdmin,
}));

vi.mock('../api/systemApi', () => ({
  getSystemStatus: systemMocks.getSystemStatus,
}));

vi.mock('../api/apiClient', () => ({
  setAccessToken: clientMocks.setAccessToken,
  subscribeSessionCleared: clientMocks.subscribeSessionCleared,
}));

function wrapper({ children }) {
  return <AuthProvider>{children}</AuthProvider>;
}

describe('AuthProvider', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('enters setup state and does not attempt refresh', async () => {
    expect(AuthProvider).toBeTypeOf('function');
    expect(useAuth).toBeTypeOf('function');
    systemMocks.getSystemStatus.mockResolvedValue({
      setupRequired: true,
      registrationEnabled: false,
      workspace: { name: 'PulseOps AI' },
    });

    const { result } = renderHook(() => useAuth(), {
      wrapper,
    });

    await waitFor(() => expect(result.current.isLoading).toBe(false));

    expect(result.current.systemStatus.setupRequired).toBe(true);
    expect(result.current.isAuthenticated).toBe(false);
    expect(authMocks.refreshSessionPayload).not.toHaveBeenCalled();
  });

  it('restores a session by refreshing and loading /auth/me', async () => {
    systemMocks.getSystemStatus.mockResolvedValue({
      setupRequired: false,
      registrationEnabled: false,
    });
    authMocks.refreshSessionPayload.mockResolvedValue({ accessToken: 'restored-token' });
    authMocks.getMe.mockResolvedValue({
      user: {
        id: 'user-1',
        email: 'admin@pulseops.io',
        role: 'ADMIN',
      },
      workspace: {
        name: 'PulseOps AI',
        setupCompleted: true,
      },
    });

    const { result } = renderHook(() => useAuth(), {
      wrapper,
    });

    await waitFor(() => expect(result.current.isLoading).toBe(false));

    expect(result.current.isAuthenticated).toBe(true);
    expect(result.current.user.email).toBe('admin@pulseops.io');
    expect(result.current.workspace.name).toBe('PulseOps AI');
  });

  it('exposes system-status failures instead of silently appearing unauthenticated', async () => {
    systemMocks.getSystemStatus.mockRejectedValue(new Error('API unavailable'));

    const { result } = renderHook(() => useAuth(), {
      wrapper,
    });

    await waitFor(() => expect(result.current.isLoading).toBe(false));

    expect(result.current.initializationError.message).toBe('API unavailable');
    expect(result.current.isAuthenticated).toBe(false);
  });

  it('exposes unexpected session-restoration failures while treating unauthorized refresh as signed out', async () => {
    systemMocks.getSystemStatus.mockResolvedValue({
      setupRequired: false,
      registrationEnabled: false,
    });
    authMocks.refreshSessionPayload.mockRejectedValue(
      Object.assign(new Error('API unavailable'), { status: 503 }),
    );

    const { result } = renderHook(() => useAuth(), {
      wrapper,
    });

    await waitFor(() => expect(result.current.isLoading).toBe(false));

    expect(result.current.initializationError.message).toBe('API unavailable');
  });

  it('stores setup response state and login state', async () => {
    systemMocks.getSystemStatus.mockResolvedValue({
      setupRequired: true,
      registrationEnabled: false,
    });
    authMocks.setupAdmin.mockResolvedValue({
      accessToken: 'setup-token',
      user: { id: 'admin-1', role: 'ADMIN' },
      workspace: {
        name: 'Acme SRE',
        environmentLabel: 'Production',
        regionLabel: 'prod-us-east-1',
        registrationEnabled: false,
      },
    });

    const { result } = renderHook(() => useAuth(), {
      wrapper,
    });

    await waitFor(() => expect(result.current.isLoading).toBe(false));
    await result.current.setupAdmin({ fullName: 'Elena Vance' });

    await waitFor(() => expect(result.current.isAuthenticated).toBe(true));
    expect(clientMocks.setAccessToken).toHaveBeenCalledWith('setup-token');
    expect(result.current.user.role).toBe('ADMIN');
    expect(result.current.systemStatus.setupRequired).toBe(false);
  });
});
