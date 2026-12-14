import { apiFetch, refreshSession } from './apiClient';

export function setupAdmin(payload) {
  return apiFetch('/setup/admin', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function login(payload) {
  return apiFetch('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function register(payload) {
  return apiFetch('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function refreshSessionPayload() {
  return refreshSession();
}

export function logout() {
  return apiFetch('/auth/logout', {
    method: 'POST',
    skipAuthRefresh: true,
  });
}

export function getMe() {
  return apiFetch('/auth/me');
}
