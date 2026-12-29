import { describe, expect, it } from "vitest";
import { stageLabel, statusLabel } from "./format";

describe("labels", () => {
  it("renders conversation status in pt-BR by default vocabulary", () => {
    expect(statusLabel("WAITING_HUMAN", "pt-BR")).toBe("Handoff");
    expect(statusLabel("OPEN", "en")).toBe("Open");
  });

  it("renders pipeline stages", () => {
    expect(stageLabel("QUALIFYING", "pt-BR")).toBe("Qualificando");
    expect(stageLabel("WON", "en")).toBe("Won");
  });
});
