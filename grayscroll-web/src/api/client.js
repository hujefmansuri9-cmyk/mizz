import { Capacitor } from '@capacitor/core';

const API_BASE_STORAGE_KEY = 'grayscroll_api_base';

export function getApiBaseUrl() {
  if (!Capacitor.isNativePlatform()) {
    return import.meta.env.VITE_API_URL || '';
  }
  return (
    localStorage.getItem(API_BASE_STORAGE_KEY) ||
    import.meta.env.VITE_API_URL ||
    'http://10.0.2.2:4000'
  ).replace(/\/$/, '');
}

export function setApiBaseUrl(url) {
  const cleaned = String(url || '').trim().replace(/\/$/, '');
  if (cleaned) localStorage.setItem(API_BASE_STORAGE_KEY, cleaned);
  else localStorage.removeItem(API_BASE_STORAGE_KEY);
}

function getToken() {
  return localStorage.getItem('grayscroll_token') || '';
}

export function setToken(token) {
  if (token) localStorage.setItem('grayscroll_token', token);
  else localStorage.removeItem('grayscroll_token');
}

async function request(path, options = {}) {
  const token = getToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {})
  };

  const res = await fetch(`${getApiBaseUrl()}${path}`, { ...options, headers });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export const api = {
  getAuthConfig: () => request('/api/auth/config'),
  signInGoogle: (payload) =>
    request('/api/auth/google', { method: 'POST', body: JSON.stringify(payload) }),
  getOverview: () => request('/api/dashboard/overview'),
  saveLimits: (payload) =>
    request('/api/dashboard/limits', { method: 'PUT', body: JSON.stringify(payload) }),
  syncDailyNativeTotals: (payload) =>
    request('/api/sync/daily', { method: 'POST', body: JSON.stringify(payload) }),
  getAiSummary: () => request('/api/dashboard/ai-summary'),
  getLeaderboard: () => request('/api/dashboard/friends/leaderboard'),
  joinFriendChallenge: (inviteCode) =>
    request('/api/dashboard/friends/join', {
      method: 'POST',
      body: JSON.stringify({ inviteCode })
    }),
  createPairingCode: () => request('/api/auth/pairing-code', { method: 'POST' })
};
