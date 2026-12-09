import axios, { AxiosError } from 'axios';
import type { ApiResponse } from '../types';

const TOKEN_STORAGE_KEY = 'linksafe_auth_token';
const USER_STORAGE_KEY = 'linksafe_auth_user';

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined) || '/linksafe_api';

export const tokenStorage = {
  getToken: (): string | null => localStorage.getItem(TOKEN_STORAGE_KEY),
  setToken: (token: string): void => localStorage.setItem(TOKEN_STORAGE_KEY, token),
  clearToken: (): void => localStorage.removeItem(TOKEN_STORAGE_KEY),
  getUser: <T>(): T | null => {
    try {
      const raw = localStorage.getItem(USER_STORAGE_KEY);
      return raw ? (JSON.parse(raw) as T) : null;
    } catch {
      return null;
    }
  },
  setUser: (user: unknown): void => localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user)),
  clearAll: (): void => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
  },
};

type UnauthorizedListener = () => void;
const unauthorizedListeners = new Set<UnauthorizedListener>();

export function onSessionExpired(cb: UnauthorizedListener): () => void {
  unauthorizedListeners.add(cb);
  return () => unauthorizedListeners.delete(cb);
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    Accept: 'application/json',
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status;
    const reqUrl = error.config?.url || '';
    const isAuthAttempt = reqUrl.includes('/api/auth/login') || reqUrl.includes('/api/auth/register');

    if (status === 401 && !isAuthAttempt && tokenStorage.getToken()) {
      tokenStorage.clearAll();
      unauthorizedListeners.forEach((cb) => cb());
    }
    return Promise.reject(error);
  }
);

export function extractApiError(err: unknown, fallback = 'Request failed. Please try again.'): string {
  if (axios.isAxiosError<ApiResponse<unknown>>(err)) {
    const data = err.response?.data;
    if (data?.message) return data.message;
    if (data?.error) return data.error;
    if (err.code === 'ECONNABORTED') return 'Request timed out. Verify PHP & FastAPI services are running.';
    if (!err.response) return 'Network error: Unable to reach LinkSafe PHP API.';
  }
  if (err instanceof Error && err.message) return err.message;
  return fallback;
}
