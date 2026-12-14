import { apiFetch } from './apiClient';

export function getSystemStatus() {
  return apiFetch('/system/status');
}
