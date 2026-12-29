import { describe, expect, it } from "vitest";
import { budgetLabel, formatTime, senderLabel, sourceLabel, stageLabel, statusLabel } from "./format";

describe("labels", () => {
  it("renders conversation status in pt-BR by default vocabulary", () => {
    expect(statusLabel("WAITING_HUMAN", "pt-BR")).toBe("Handoff");
    expect(statusLabel("OPEN", "en")).toBe("Open");
  });

  it("renders pipeline stages", () => {
    expect(stageLabel("QUALIFYING", "pt-BR")).toBe("Qualificando");
    expect(stageLabel("WON", "en")).toBe("Won");
  });

  it("formats timestamps in America/Sao_Paulo", () => {
    expect(formatTime("2026-12-29T15:00:00Z", "pt-BR")).toContain("12:00");
  });

  it("translates qualification sources", () => {
    expect(sourceLabel("DEMO", "pt-BR")).toBe("Agente de demonstração");
    expect(sourceLabel("FALLBACK", "en")).toBe("Rules fallback");
  });

  it("translates named budget ranges", () => {
    expect(budgetLabel("economico", "pt-BR")).toBe("Faixa econômica");
    expect(budgetLabel("R$ 9 mil", "en")).toBe("R$ 9 thousand");
    expect(budgetLabel("R$ 9 thousand", "en")).toBe("R$ 9 thousand");
  });

  it("translates message sender labels", () => {
    expect(senderLabel("CUSTOMER", "Cliente", "en")).toBe("Customer");
    expect(senderLabel("AI", "Agente IA", "en")).toBe("AI agent");
    expect(senderLabel("AGENT", "Marina Costa", "en")).toBe("Marina Costa");
  });
});
