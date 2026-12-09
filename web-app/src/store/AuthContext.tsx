import React, { createContext, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';
import { onSessionExpired, tokenStorage } from '../services/apiClient';
import type { User } from '../types';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isBootstrapping: boolean;
  setAuthSession: (user: User, token: string) => void;
  updateUserInfo: (user: User) => void;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [token, setToken] = useState<string | null>(() => tokenStorage.getToken());
  const [user, setUser] = useState<User | null>(() => tokenStorage.getUser<User>());
  const [isBootstrapping, setIsBootstrapping] = useState<boolean>(() => Boolean(tokenStorage.getToken()));

  useEffect(() => {
    const unsubscribe = onSessionExpired(() => {
      setToken(null);
      setUser(null);
    });
    return unsubscribe;
  }, []);

  useEffect(() => {
    let active = true;
    async function verifySession() {
      const storedToken = tokenStorage.getToken();
      if (!storedToken) {
        if (active) setIsBootstrapping(false);
        return;
      }
      try {
        const me = await authService.getMe();
        if (!active) return;
        setUser(me);
        tokenStorage.setUser(me);
      } catch {
        if (!active) return;
        tokenStorage.clearAll();
        setToken(null);
        setUser(null);
      } finally {
        if (active) setIsBootstrapping(false);
      }
    }
    verifySession();
    return () => {
      active = false;
    };
  }, []);

  const setAuthSession = (nextUser: User, nextToken: string) => {
    tokenStorage.setToken(nextToken);
    tokenStorage.setUser(nextUser);
    setToken(nextToken);
    setUser(nextUser);
  };

  const updateUserInfo = (nextUser: User) => {
    tokenStorage.setUser(nextUser);
    setUser(nextUser);
  };

  const logout = async () => {
    try {
      await authService.logout();
    } catch {
      // Ignore network errors during logout cleanup
    } finally {
      tokenStorage.clearAll();
      setToken(null);
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: Boolean(token),
        isBootstrapping,
        setAuthSession,
        updateUserInfo,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
