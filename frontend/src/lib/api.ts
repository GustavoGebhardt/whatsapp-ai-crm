import { readLocale } from "./i18n";
import { messages } from "./messages";
import type { ApiError } from "./types";

const TOKEN_KEY = "atende.token";

/** Fired when the API rejects a token that was in use, so the session can end in one place. */
export const SESSION_EXPIRED = "atende:session-expired";

export function getToken(): string | null {
  return typeof window === "undefined" ? null : window.localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (token) window.localStorage.setItem(TOKEN_KEY, token);
  else window.localStorage.removeItem(TOKEN_KEY);
}

export class ApiRequestError extends Error {
  status: number;
  code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

/** What to show for any failure. Network errors have a technical message that helps nobody. */
export function errorText(error: unknown): string {
  return error instanceof ApiRequestError ? error.message : messages[readLocale()].requestFailed;
}

/** A proxy in front of the API can answer with an HTML page, which is not worth a parsing error. */
function parse(text: string): unknown {
  try {
    return text ? JSON.parse(text) : null;
  } catch {
    return null;
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body) headers.set("Content-Type", "application/json");
  headers.set("Accept-Language", readLocale());
  const token = getToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(path, { ...init, headers });
  const data = parse(await response.text());
  if (!response.ok) {
    if (response.status === 401 && token) {
      setToken(null);
      window.dispatchEvent(new Event(SESSION_EXPIRED));
    }
    const error = data as ApiError | null;
    throw new ApiRequestError(
      response.status,
      error?.code ?? "ERROR",
      error?.message ?? messages[readLocale()].requestFailed,
    );
  }
  return data as T;
}
