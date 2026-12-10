import { useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import * as authApi from '../api/auth';
import { onSessionExpired } from '../api/client';
import type { User } from '../api/types';
import { AuthContext, type AuthContextValue, type AuthStatus } from './authContext';

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [user, setUser] = useState<User | null>(null);
  const [status, setStatus] = useState<AuthStatus>('loading');

  useEffect(() => {
    // After a reload the access token is gone (memory only); try the refresh cookie.
    let cancelled = false;
    authApi
      .refreshSession()
      .then((session) => {
        if (!cancelled) {
          setUser(session.user);
          setStatus('authenticated');
        }
      })
      .catch(() => {
        if (!cancelled) setStatus('anonymous');
      });

    onSessionExpired(() => {
      setUser(null);
      setStatus('anonymous');
      queryClient.clear();
    });
    return () => {
      cancelled = true;
      onSessionExpired(null);
    };
  }, [queryClient]);

  const login = useCallback(async (email: string, password: string) => {
    const session = await authApi.login(email, password);
    setUser(session.user);
    setStatus('authenticated');
    return session.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
      setStatus('anonymous');
      queryClient.clear();
    }
  }, [queryClient]);

  const value = useMemo<AuthContextValue>(
    () => ({ user, status, login, logout }),
    [user, status, login, logout],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
