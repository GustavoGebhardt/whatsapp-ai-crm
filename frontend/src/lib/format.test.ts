import { describe, expect, it } from "vitest";
import { budgetLabel, formatTime, formatWhen, intentLabel, phoneLabel, senderLabel, sourceLabel, stageLabel, statusLabel } from "./format";

describe("labels", () => {
  it("says who has the conversation", () => {
    expect(statusLabel("WAITING_HUMAN", "pt-BR")).toBe("Esperando");
    expect(statusLabel("OPEN", "en")).toBe("With the AI");
  });

  it("names pipeline stages", () => {
    expect(stageLabel("QUALIFYING", "pt-BR")).toBe("Qualificando");
    expect(stageLabel("WON", "en")).toBe("Won");
  });

  it("shows a word the table does not know instead of hiding it", () => {
    expect(intentLabel("REVENDA", "pt-BR")).toBe("REVENDA");
    expect(intentLabel(null, "pt-BR")).toBeNull();
  });

  it("translates budgets and sources", () => {
    expect(budgetLabel("economico", "pt-BR")).toBe("Faixa econômica");
    expect(budgetLabel("R$ 9 mil", "en")).toBe("R$ 9 thousand");
    expect(sourceLabel("FALLBACK", "en")).toBe("Rules fallback");
  });

  it("calls people by name and machines by role", () => {
    expect(senderLabel({ senderType: "AGENT", senderName: "Marina Costa" }, "en")).toBe("Marina Costa");
    expect(senderLabel({ senderType: "AI", senderName: "Agente IA" }, "pt-BR")).toBe("IA");
  });
});

describe("times and phones", () => {
  it("uses the time of São Paulo", () => {
    expect(formatTime("2026-12-29T15:00:00Z", "pt-BR")).toBe("12:00");
  });

  it("shows the hour today and the date before that", () => {
    const now = Date.parse("2026-12-29T20:00:00Z");
    expect(formatWhen("2026-12-29T15:00:00Z", now, "pt-BR")).toBe("12:00");
    expect(formatWhen("2026-12-24T15:00:00Z", now, "pt-BR")).toBe("24 dez");
  });

  it("groups Brazilian phones and leaves others alone", () => {
    expect(phoneLabel("+5511988112201")).toBe("+55 11 98811-2201");
    expect(phoneLabel("+14155550100")).toBe("+14155550100");
  });
});
