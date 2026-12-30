"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, errorText, getToken, SESSION_EXPIRED, setToken } from "./api";
import type { User } from "./types";

type Session = {
  user: User | null;
  ready: boolean;
  /** The signed-in user could not be checked, which is not the same as being signed out. */
  error: string | null;
  retry: () => void;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
};

const SessionContext = createContext<Session | null>(null);

export function SessionProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [ready, setReady] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const restore = useCallback(async () => {
    try {
      setUser(getToken() ? await api<User>("/api/auth/me") : null);
      setError(null);
    } catch (failure) {
      // The API layer drops a rejected token. If it is still there, the server just did not answer.
      setError(getToken() ? errorText(failure) : null);
    }
    setReady(true);
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- the token lives in localStorage, unknown while rendering on the server
    void restore();
    const endSession = () => setUser(null);
    window.addEventListener(SESSION_EXPIRED, endSession);
    return () => window.removeEventListener(SESSION_EXPIRED, endSession);
  }, [restore]);

  const value = useMemo<Session>(
    () => ({
      user,
      ready,
      error,
      retry: restore,
      async login(email, password) {
        const result = await api<{ token: string; user: User }>("/api/auth/login", {
          method: "POST",
          body: JSON.stringify({ email, password }),
        });
        setToken(result.token);
        setError(null);
        setUser(result.user);
      },
      logout() {
        setToken(null);
        setUser(null);
      },
    }),
    [user, ready, error, restore],
  );

  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession() {
  const session = useContext(SessionContext);
  if (!session) throw new Error("SessionProvider missing");
  return session;
}
