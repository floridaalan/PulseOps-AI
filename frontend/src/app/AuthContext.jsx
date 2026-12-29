import {
  useCallback,
  useEffect,
  useMemo,
  useState,
} from 'react';
import {
  getMe,
  login as loginRequest,
  logout as logoutRequest,
  refreshSessionPayload,
  register as registerRequest,
  setupAdmin as setupAdminRequest,
} from '../api/authApi';
import { setAccessToken, subscribeSessionCleared } from '../api/apiClient';
import { getSystemStatus } from '../api/systemApi';
import { AuthContext } from './authContext';

export function AuthProvider({ children }) {
  const [systemStatus, setSystemStatus] = useState(null);
  const [initializationError, setInitializationError] = useState(null);
  const [user, setUser] = useState(null);
  const [workspace, setWorkspace] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  const clearAuthenticatedState = useCallback(() => {
    setAccessToken(null);
    setUser(null);
    setWorkspace(null);
  }, []);

  const initializeSession = useCallback(async () => {
    setIsLoading(true);
    setInitializationError(null);
    try {
      const status = await getSystemStatus();
      setSystemStatus(status);

      if (!status.setupRequired) {
        try {
          await refreshSessionPayload();
          const session = await getMe();
          setUser(session.user);
          setWorkspace(session.workspace);
        } catch (error) {
          clearAuthenticatedState();
          if (error.status !== 401) {
            setInitializationError(error);
          }
        }
      }
    } catch (error) {
      setSystemStatus(null);
      setInitializationError(error);
      clearAuthenticatedState();
    } finally {
      setIsLoading(false);
    }
  }, [clearAuthenticatedState]);

  useEffect(() => {
    initializeSession();
  }, [initializeSession]);

  useEffect(() => subscribeSessionCleared(() => {
    setUser(null);
    setWorkspace(null);
  }), []);

  const applyAuthResponse = useCallback((response) => {
    setAccessToken(response.accessToken);
    setUser(response.user);
    setWorkspace(response.workspace);
  }, []);

  const setupAdmin = useCallback(async (payload) => {
    const response = await setupAdminRequest(payload);
    applyAuthResponse(response);
    setSystemStatus((current) => current ? {
      ...current,
      setupRequired: false,
      registrationEnabled: response.workspace.registrationEnabled,
      workspace: {
        name: response.workspace.name,
        environmentLabel: response.workspace.environmentLabel,
        regionLabel: response.workspace.regionLabel,
      },
    } : current);
    return response;
  }, [applyAuthResponse]);

  const login = useCallback(async (payload) => {
    const response = await loginRequest(payload);
    applyAuthResponse(response);
    return response;
  }, [applyAuthResponse]);

  const register = useCallback(async (payload) => {
    const response = await registerRequest(payload);
    applyAuthResponse(response);
    return response;
  }, [applyAuthResponse]);

  const logout = useCallback(async () => {
    try {
      await logoutRequest();
    } finally {
      clearAuthenticatedState();
    }
  }, [clearAuthenticatedState]);

  const value = useMemo(() => ({
    systemStatus,
    initializationError,
    user,
    workspace,
    isAuthenticated: Boolean(user),
    isLoading,
    setupAdmin,
    login,
    register,
    logout,
    refreshStatus: initializeSession,
  }), [
    systemStatus,
    initializationError,
    user,
    workspace,
    isLoading,
    setupAdmin,
    login,
    register,
    logout,
    initializeSession,
  ]);

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export default AuthProvider;
