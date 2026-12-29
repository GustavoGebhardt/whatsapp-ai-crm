import type { ApiError } from "./types";

const TOKEN_KEY = "atende.token";

export function getToken(): string | null {
  if (typeof window === "undefined") {
    return null;
  }
  return window.localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (typeof window === "undefined") {
    return;
  }
  if (token) {
    window.localStorage.setItem(TOKEN_KEY, token);
  } else {
    window.localStorage.removeItem(TOKEN_KEY);
  }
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

function requestFailedMessage() {
  if (typeof window !== "undefined" && window.localStorage.getItem("atende.locale") === "en") {
    return "Could not complete the request.";
  }
  return "Não foi possível concluir a solicitação.";
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (!headers.has("Content-Type") && init.body) {
    headers.set("Content-Type", "application/json");
  }
  const token = getToken();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  if (typeof window !== "undefined" && !headers.has("Accept-Language")) {
    const locale = window.localStorage.getItem("atende.locale");
    headers.set("Accept-Language", locale === "en" ? "en" : "pt-BR");
  }
  const response = await fetch(path, { ...init, headers });
  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  const data = text ? (JSON.parse(text) as unknown) : null;
  if (!response.ok) {
    const error = data as ApiError | null;
    throw new ApiRequestError(
      response.status,
      error?.code ?? "ERROR",
      error?.message ?? requestFailedMessage(),
    );
  }
  return data as T;
}
