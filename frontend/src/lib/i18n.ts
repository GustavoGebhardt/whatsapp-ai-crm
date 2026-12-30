"use client";

import { useEffect, useSyncExternalStore } from "react";
import { messages, type Messages } from "./messages";

export type Locale = "pt-BR" | "en";

const STORAGE_KEY = "atende.locale";
const listeners = new Set<() => void>();

export function readLocale(): Locale {
  return typeof window !== "undefined" && window.localStorage.getItem(STORAGE_KEY) === "en" ? "en" : "pt-BR";
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  window.addEventListener("storage", listener);
  return () => {
    listeners.delete(listener);
    window.removeEventListener("storage", listener);
  };
}

function toggle() {
  window.localStorage.setItem(STORAGE_KEY, readLocale() === "en" ? "pt-BR" : "en");
  listeners.forEach((listener) => listener());
}

/** The chosen language lives in localStorage; every component and open tab reads the same value. */
export function useI18n(): { locale: Locale; t: Messages; toggle: () => void } {
  const locale = useSyncExternalStore<Locale>(subscribe, readLocale, () => "pt-BR");
  useEffect(() => {
    document.documentElement.lang = locale;
  }, [locale]);
  return { locale, t: messages[locale], toggle };
}
