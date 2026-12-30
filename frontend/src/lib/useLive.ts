"use client";

import { useCallback, useEffect, useState } from "react";
import { api, errorText } from "./api";

type State<T> = { path: string | null; data: T | null; error: string | null };

/**
 * Reads an endpoint and keeps reading it while the tab is visible, so a screen left open stays true.
 * A failed refresh keeps the last good data and reports the error beside it. Pass null to wait.
 */
export function useLive<T>(path: string | null, everyMs: number) {
  const [state, setState] = useState<State<T>>({ path: null, data: null, error: null });
  const [version, setVersion] = useState(0);

  useEffect(() => {
    if (!path) return;
    let current: AbortController | null = null;

    const load = () => {
      if (document.visibilityState === "hidden") return;
      current?.abort();
      const request = new AbortController();
      current = request;
      api<T>(path, { signal: request.signal })
        .then((data) => {
          if (!request.signal.aborted) setState({ path, data, error: null });
        })
        .catch((error: unknown) => {
          if (request.signal.aborted) return;
          setState((previous) => ({
            path,
            data: previous.path === path ? previous.data : null,
            error: errorText(error),
          }));
        });
    };

    load();
    const timer = window.setInterval(load, everyMs);
    document.addEventListener("visibilitychange", load);
    return () => {
      current?.abort();
      window.clearInterval(timer);
      document.removeEventListener("visibilitychange", load);
    };
  }, [path, everyMs, version]);

  const refresh = useCallback(() => setVersion((value) => value + 1), []);
  /** Shows an answer the server already gave to a write, without waiting for the next read. */
  const replace = useCallback((data: T) => setState({ path, data, error: null }), [path]);

  const current = state.path === path;
  return { data: current ? state.data : null, error: current ? state.error : null, refresh, replace };
}

/** Runs one write at a time and exposes its pending and error state. Resolves to true on success. */
export function useAction() {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const run = useCallback(async (work: () => Promise<unknown>) => {
    setPending(true);
    setError(null);
    try {
      await work();
      return true;
    } catch (failure) {
      setError(errorText(failure));
      return false;
    } finally {
      setPending(false);
    }
  }, []);

  return { run, pending, error };
}
