import { describe, expect, it } from "vitest";
import type { ConversationSummary } from "./types";
import { duration, LOUDEST, loudness, QUIETEST, waitingLine } from "./waiting";

const HOUR = 3_600_000;

function conversation(id: string, status: ConversationSummary["status"], waitingSince: string | null) {
  return { id, status, waitingSince } as ConversationSummary;
}

describe("the waiting line", () => {
  it("puts the longest wait first and leaves out who is not waiting", () => {
    const line = waitingLine([
      conversation("new", "WAITING_HUMAN", "2026-12-29T15:00:00Z"),
      conversation("with the AI", "OPEN", null),
      conversation("old", "WAITING_HUMAN", "2026-12-24T13:14:00Z"),
    ]);
    expect(line.map((item) => item.id)).toEqual(["old", "new"]);
  });

  it("speaks louder the longer someone waits", () => {
    const sizes = [6, 17, 48, 120].map((hours) => loudness(hours * HOUR, 120 * HOUR));
    expect(sizes).toEqual([...sizes].sort((a, b) => a - b));
    expect(sizes.at(-1)).toBe(LOUDEST);
  });

  it("stays calm when the longest wait is a few minutes", () => {
    expect(loudness(5 * 60_000, 5 * 60_000)).toBeLessThan(QUIETEST + 6);
  });

  it("names the wait with one unit", () => {
    expect(duration(30_000, "pt-BR")).toBe("1 min");
    expect(duration(17.9 * HOUR, "pt-BR")).toBe("17 h");
    expect(duration(25 * HOUR, "pt-BR")).toBe("1 dia");
    expect(duration(120 * HOUR, "en")).toBe("5 days");
  });
});
