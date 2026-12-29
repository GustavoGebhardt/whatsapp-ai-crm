import type { ConversationStatus, LeadStage } from "./types";
import type { Locale } from "./i18n";

export function formatTime(value: string | null, locale: Locale) {
  if (!value) {
    return "—";
  }
  return new Intl.DateTimeFormat(locale, {
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

export function statusLabel(status: ConversationStatus, locale: Locale) {
  const pt: Record<ConversationStatus, string> = {
    OPEN: "Aberta",
    WAITING_HUMAN: "Handoff",
    ASSIGNED: "Assumida",
    RESOLVED: "Encerrada",
  };
  const en: Record<ConversationStatus, string> = {
    OPEN: "Open",
    WAITING_HUMAN: "Handoff",
    ASSIGNED: "Assigned",
    RESOLVED: "Resolved",
  };
  return locale === "pt-BR" ? pt[status] : en[status];
}

export function intentLabel(intent: string | null, locale: Locale) {
  if (!intent) {
    return null;
  }
  const pt: Record<string, string> = {
    ORCAMENTO: "Orçamento",
    VISITA: "Visita",
    SUPORTE: "Suporte",
    COMPRA: "Compra",
    PROJETO: "Projeto",
  };
  const en: Record<string, string> = {
    ORCAMENTO: "Quote",
    VISITA: "Visit",
    SUPORTE: "Support",
    COMPRA: "Purchase",
    PROJETO: "Project",
  };
  return (locale === "pt-BR" ? pt : en)[intent] ?? intent;
}

export function timelineLabel(timeline: string | null, locale: Locale) {
  if (!timeline) {
    return null;
  }
  const pt: Record<string, string> = {
    URGENTE: "Urgente",
    ESTE_MES: "Este mês",
    FLEXIVEL: "Flexível",
    COM_A_OBRA: "Com a obra",
  };
  const en: Record<string, string> = {
    URGENTE: "Urgent",
    ESTE_MES: "This month",
    FLEXIVEL: "Flexible",
    COM_A_OBRA: "With the build",
  };
  return (locale === "pt-BR" ? pt : en)[timeline] ?? timeline;
}

export function stageLabel(stage: LeadStage, locale: Locale) {
  const pt: Record<LeadStage, string> = {
    NEW: "Novo",
    QUALIFYING: "Qualificando",
    QUALIFIED: "Qualificado",
    HANDOFF: "Handoff",
    WON: "Ganho",
    LOST: "Perdido",
  };
  const en: Record<LeadStage, string> = {
    NEW: "New",
    QUALIFYING: "Qualifying",
    QUALIFIED: "Qualified",
    HANDOFF: "Handoff",
    WON: "Won",
    LOST: "Lost",
  };
  return locale === "pt-BR" ? pt[stage] : en[stage];
}
