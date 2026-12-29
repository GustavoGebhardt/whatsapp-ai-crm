import type { ConversationStatus, LeadStage } from "./types";
import type { Locale } from "./i18n";

export const DISPLAY_TIME_ZONE = "America/Sao_Paulo";

export function formatTime(value: string | null, locale: Locale) {
  if (!value) {
    return "—";
  }
  return new Intl.DateTimeFormat(locale, {
    timeZone: DISPLAY_TIME_ZONE,
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

export function formatDay(value: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale, {
    timeZone: DISPLAY_TIME_ZONE,
    day: "2-digit",
    month: "2-digit",
  }).format(new Date(`${value}T12:00:00-03:00`));
}

export function budgetLabel(budget: string | null, locale: Locale) {
  if (!budget) {
    return null;
  }
  const pt: Record<string, string> = {
    premium: "Investimento alto",
    economico: "Faixa econômica",
  };
  const en: Record<string, string> = {
    premium: "High investment",
    economico: "Budget range",
  };
  const named = (locale === "pt-BR" ? pt : en)[budget];
  if (named) {
    return named;
  }
  if (locale === "en") {
    return budget.replace(/\bmil\b/gi, "thousand");
  }
  return budget;
}

export function sourceLabel(source: string | null, locale: Locale) {
  if (!source) {
    return null;
  }
  const pt: Record<string, string> = {
    DEMO: "Agente de demonstração",
    FALLBACK: "Regras de contingência",
    LLM: "Modelo de linguagem",
    OPENAI: "Modelo de linguagem",
  };
  const en: Record<string, string> = {
    DEMO: "Demo agent",
    FALLBACK: "Rules fallback",
    LLM: "Language model",
    OPENAI: "Language model",
  };
  return (locale === "pt-BR" ? pt : en)[source] ?? source;
}

export function initials(name: string | null, phone: string) {
  const source = (name ?? phone).trim();
  const parts = source.split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return "?";
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function senderLabel(
  senderType: "CUSTOMER" | "AI" | "AGENT" | "SYSTEM",
  senderName: string,
  locale: Locale,
) {
  if (senderType === "CUSTOMER") {
    return locale === "pt-BR" ? "Cliente" : "Customer";
  }
  if (senderType === "AI") {
    return locale === "pt-BR" ? "Agente IA" : "AI agent";
  }
  if (senderType === "SYSTEM") {
    return locale === "pt-BR" ? "Sistema" : "System";
  }
  if (!senderName || senderName === "Atendente") {
    return locale === "pt-BR" ? "Atendente" : "Agent";
  }
  return senderName;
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
