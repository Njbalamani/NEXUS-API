import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { createContext, useContext } from 'react';
import { api } from '../api/client';
import type { TokenResponse, User } from '../api/types';

interface AuthContextValue {
  user: User | null;
  ready: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName: string, organizationName: string) => Promise<void>;
  logout: () => void;
  refresh: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [ready, setReady] = useState(false);

  const loadUser = useCallback(async () => {
    if (!localStorage.getItem('nexus_token')) {
      setUser(null);
      setReady(true);
      return;
    }
    try {
      setUser(await api<User>('/api/v1/auth/me'));
    } catch {
      localStorage.removeItem('nexus_token');
      localStorage.removeItem('nexus_refresh');
      setUser(null);
    } finally {
      setReady(true);
    }
  }, []);

  useEffect(() => { void loadUser(); }, [loadUser]);

  const login = useCallback(async (email: string, password: string) => {
    const tokens = await api<TokenResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
      skipAuth: true,
    });
    localStorage.setItem('nexus_token', tokens.accessToken);
    if (tokens.refreshToken) localStorage.setItem('nexus_refresh', tokens.refreshToken);
    await loadUser();
  }, [loadUser]);

  const register = useCallback(async (email: string, password: string, fullName: string, organizationName: string) => {
    await api('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify({ email, password, fullName, organizationName }),
      skipAuth: true,
    });
    await login(email, password);
  }, [login]);

  const logout = useCallback(() => {
    localStorage.removeItem('nexus_token');
    localStorage.removeItem('nexus_refresh');
    setUser(null);
  }, []);

  const refresh = useCallback(async () => {
    const token = localStorage.getItem('nexus_refresh');
    if (!token) throw new Error('No refresh token available');
    const tokens = await api<TokenResponse>('/api/v1/auth/refresh', {
      method: 'POST',
      body: JSON.stringify({ refreshToken: token }),
      skipAuth: true,
    });
    localStorage.setItem('nexus_token', tokens.accessToken);
    if (tokens.refreshToken) localStorage.setItem('nexus_refresh', tokens.refreshToken);
    await loadUser();
  }, [loadUser]);

  const value = useMemo(() => ({ user, ready, login, register, logout, refresh }), [user, ready, login, register, logout, refresh]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
