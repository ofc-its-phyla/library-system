import { apiClient, refreshSession, tokenStore } from './client';
import type { LoginResponse, User } from './types';

export async function login(email: string, password: string): Promise<LoginResponse> {
  const res = await apiClient.post<LoginResponse>('/auth/login', { email, password });
  tokenStore.set(res.data.accessToken);
  return res.data;
}

export async function logout(): Promise<void> {
  try {
    await apiClient.post('/auth/logout');
  } finally {
    tokenStore.set(null);
  }
}

export async function fetchMe(): Promise<User> {
  const res = await apiClient.get<User>('/auth/me');
  return res.data;
}

/** Restores the session from the refresh cookie after a page reload. */
export { refreshSession };
