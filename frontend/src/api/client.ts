import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { strings, type ErrorCode } from '../lib/strings';
import type { ApiErrorBody, AppError, LoginResponse } from './types';

export const API_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api';

// ---- Access token: kept in memory only, never in localStorage (CLAUDE.md section 11). ----
let accessToken: string | null = null;

export const tokenStore = {
  get: (): string | null => accessToken,
  set: (token: string | null): void => {
    accessToken = token;
  },
};

// Called when the session cannot be refreshed, so the app can show the login page.
let sessionExpiredHandler: (() => void) | null = null;
export function onSessionExpired(handler: (() => void) | null): void {
  sessionExpiredHandler = handler;
}

/** All HTTP goes through this client. withCredentials sends the httpOnly refresh cookie. */
export const apiClient = axios.create({
  baseURL: API_URL,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
});

apiClient.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

const AUTH_PATHS = ['/auth/login', '/auth/refresh', '/auth/logout'];

interface RetryableConfig extends InternalAxiosRequestConfig {
  _retried?: boolean;
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetryableConfig | undefined;
    const isAuthCall = AUTH_PATHS.some((p) => original?.url?.endsWith(p));
    if (error.response?.status === 401 && original && !original._retried && !isAuthCall) {
      original._retried = true;
      try {
        const session = await refreshSession();
        original.headers.Authorization = `Bearer ${session.accessToken}`;
        return apiClient(original);
      } catch {
        tokenStore.set(null);
        sessionExpiredHandler?.();
      }
    }
    return Promise.reject(error);
  },
);

// Several requests can fail with 401 at once; they all wait for one refresh call.
let refreshInFlight: Promise<LoginResponse> | null = null;

export function refreshSession(): Promise<LoginResponse> {
  refreshInFlight ??= apiClient
    .post<LoginResponse>('/auth/refresh')
    .then((res) => {
      tokenStore.set(res.data.accessToken);
      return res.data;
    })
    .finally(() => {
      refreshInFlight = null;
    });
  return refreshInFlight;
}

function isErrorCode(code: unknown): code is ErrorCode {
  return typeof code === 'string' && code in strings.errors;
}

/** Turns any failure into a code + friendly message for the UI. */
export function toAppError(error: unknown): AppError {
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return { code: 'NETWORK', message: strings.errors.NETWORK };
    }
    const body = error.response.data as Partial<ApiErrorBody> | undefined;
    const code: ErrorCode = isErrorCode(body?.code) ? body.code : 'UNKNOWN';
    return { code, message: strings.errors[code], status: error.response.status };
  }
  return { code: 'UNKNOWN', message: strings.errors.UNKNOWN };
}
