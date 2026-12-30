"use client";

import { useSyncExternalStore } from "react";
import type { Locale } from "./i18n";
import type { ConversationSummary } from "./types";

const MINUTE = 60_000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

export const QUIETEST = 18;
export const LOUDEST = 66;

export type Waiting = ConversationSummary & { waitingSince: string };

/** Everyone waiting for a person, the longest wait first. */
export function waitingLine(conversations: ConversationSummary[]): Waiting[] {
  return conversations
    .filter((item): item is Waiting => item.status === "WAITING_HUMAN" && item.waitingSince !== null)
    .sort((a, b) => a.waitingSince.localeCompare(b.waitingSince));
}

/**
 * Type size, in pixels, for someone who has waited this long. It is relative to the longest wait, so the
 * order stays visible in a calm hour and in a bad week. Nobody shouts before two hours of waiting.
 */
export function loudness(waitedMs: number, longestMs: number): number {
  const share = Math.min(1, Math.max(0, waitedMs) / Math.max(longestMs, 2 * HOUR));
  return Math.round(QUIETEST + (LOUDEST - QUIETEST) * share ** 0.85);
}

/** "5 dias", "17 h", "12 min". One unit is enough to decide who comes first. */
export function duration(ms: number, locale: Locale): string {
  if (ms >= DAY) {
    const days = Math.floor(ms / DAY);
    const unit = locale === "en" ? (days === 1 ? "day" : "days") : days === 1 ? "dia" : "dias";
    return `${days} ${unit}`;
  }
  if (ms >= HOUR) return `${Math.floor(ms / HOUR)} h`;
  return `${Math.max(1, Math.floor(ms / MINUTE))} min`;
}

const subscribeToClock = (tick: () => void) => {
  const timer = window.setInterval(tick, MINUTE / 4);
  return () => window.clearInterval(timer);
};
const minuteNow = () => Math.floor(Date.now() / MINUTE) * MINUTE;

/** The current time, moving once a minute so that waits grow on a screen left open. */
export function useNow(): number {
  return useSyncExternalStore(subscribeToClock, minuteNow, () => 0);
}
