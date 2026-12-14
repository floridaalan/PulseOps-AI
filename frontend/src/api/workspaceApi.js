import { apiFetch } from './apiClient';

export function getWorkspace() {
  return apiFetch('/workspace');
}

export function updateWorkspace(payload) {
  return apiFetch('/workspace', {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}
