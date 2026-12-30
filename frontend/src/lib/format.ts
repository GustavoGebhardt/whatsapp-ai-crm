import type { Locale } from "./i18n";
import type { ConversationStatus, ConversationSummary, LeadStage, MessageView } from "./types";

const TIME_ZONE = "America/Sao_Paulo";

type Table<K extends string = string> = Record<Locale, Record<K, string>>;

const STATUS: Table<ConversationStatus> = {
  "pt-BR": { OPEN: "Com a IA", WAITING_HUMAN: "Esperando", ASSIGNED: "Com a equipe", RESOLVED: "Encerrada" },
  en: { OPEN: "With the AI", WAITING_HUMAN: "Waiting", ASSIGNED: "With the team", RESOLVED: "Closed" },
};

const STAGE: Table<LeadStage> = {
  "pt-BR": {
    NEW: "Novo",
    QUALIFYING: "Qualificando",
    QUALIFIED: "Qualificado",
    HANDOFF: "Com a equipe",
    WON: "Ganho",
    LOST: "Perdido",
  },
  en: {
    NEW: "New",
    QUALIFYING: "Qualifying",
    QUALIFIED: "Qualified",
    HANDOFF: "With the team",
    WON: "Won",
    LOST: "Lost",
  },
};

const INTENT: Table = {
  "pt-BR": { ORCAMENTO: "Orçamento", VISITA: "Visita", SUPORTE: "Suporte", COMPRA: "Compra", PROJETO: "Projeto" },
  en: { ORCAMENTO: "Quote", VISITA: "Visit", SUPORTE: "Support", COMPRA: "Purchase", PROJETO: "Project" },
};

const TIMELINE: Table = {
  "pt-BR": { URGENTE: "Urgente", ESTE_MES: "Este mês", FLEXIVEL: "Flexível", COM_A_OBRA: "Com a obra" },
  en: { URGENTE: "Urgent", ESTE_MES: "This month", FLEXIVEL: "Flexible", COM_A_OBRA: "With the build" },
};

const BUDGET: Table = {
  "pt-BR": { premium: "Investimento alto", economico: "Faixa econômica" },
  en: { premium: "High investment", economico: "Budget range" },
};

const SOURCE: Table = {
  "pt-BR": {
    DEMO: "Agente de demonstração",
    FALLBACK: "Regras de contingência",
    LLM: "Modelo de linguagem",
    OPENAI: "Modelo de linguagem",
  },
  en: { DEMO: "Demo agent", FALLBACK: "Rules fallback", LLM: "Language model", OPENAI: "Language model" },
};

/** The model may answer with a word outside the table; showing it beats hiding it. */
function lookup(table: Table, value: string | null, locale: Locale) {
  return value ? (table[locale][value] ?? value) : null;
}

export const statusLabel = (status: ConversationStatus, locale: Locale) => STATUS[locale][status];
export const stageLabel = (stage: LeadStage, locale: Locale) => STAGE[locale][stage];
export const intentLabel = (intent: string | null, locale: Locale) => lookup(INTENT, intent, locale);
export const timelineLabel = (timeline: string | null, locale: Locale) => lookup(TIMELINE, timeline, locale);
export const sourceLabel = (source: string | null, locale: Locale) => lookup(SOURCE, source, locale);

export function budgetLabel(budget: string | null, locale: Locale) {
  const label = lookup(BUDGET, budget, locale);
  return locale === "en" ? (label?.replace(/\bmil\b/gi, "thousand") ?? null) : label;
}

export function senderLabel(message: Pick<MessageView, "senderType" | "senderName">, locale: Locale) {
  const en = locale === "en";
  switch (message.senderType) {
    case "CUSTOMER":
      return en ? "Customer" : "Cliente";
    case "AI":
      return en ? "AI" : "IA";
    case "SYSTEM":
      return en ? "System" : "Sistema";
    case "AGENT":
      return message.senderName && message.senderName !== "Atendente" ? message.senderName : en ? "Agent" : "Atendente";
  }
}

export function customerLabel(customer: Pick<ConversationSummary, "customerName" | "customerPhone">) {
  return customer.customerName ?? phoneLabel(customer.customerPhone);
}

/** "+5511988112201" becomes "+55 11 98811-2201". Anything else is shown as it came. */
export function phoneLabel(phone: string) {
  const match = /^\+?55(\d{2})(\d{4,5})(\d{4})$/.exec(phone);
  return match ? `+55 ${match[1]} ${match[2]}-${match[3]}` : phone;
}

export function formatTime(value: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale, { timeZone: TIME_ZONE, hour: "2-digit", minute: "2-digit" }).format(
    new Date(value),
  );
}

export function formatDay(value: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale, { timeZone: TIME_ZONE, day: "numeric", month: "short" })
    .format(new Date(value))
    .replace(" de ", " ")
    .replace(".", "");
}

/** Today shows the hour, any other day shows the date. */
export function formatWhen(value: string, now: number, locale: Locale) {
  const today = formatDay(new Date(now).toISOString(), locale);
  const day = formatDay(value, locale);
  return day === today ? formatTime(value, locale) : day;
}

export function formatWeekday(day: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale, { timeZone: TIME_ZONE, weekday: "short" })
    .format(new Date(`${day}T12:00:00-03:00`))
    .replace(".", "");
}

export function formatNumber(value: number, locale: Locale, digits = 0) {
  return new Intl.NumberFormat(locale, { maximumFractionDigits: digits }).format(value);
}
