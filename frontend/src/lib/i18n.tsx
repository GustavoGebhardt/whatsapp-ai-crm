"use client";

import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

export type Locale = "pt-BR" | "en";

const dictionaries = {
  "pt-BR": {
    product: "Atende",
    tagline: "Atendimento no WhatsApp com qualificação por IA",
    demoNote: "Demo pessoal",
    loginTitle: "Entrar no painel",
    loginSubtitle: "Use uma conta de demonstração para explorar o fluxo completo.",
    email: "E-mail",
    password: "Senha",
    enter: "Entrar",
    loggingIn: "Entrando…",
    demoAdmin: "Admin: admin@atende.demo",
    demoAgent: "Agente: agente@atende.demo",
    demoPassword: "Senha: AtendeDemo!2026",
    dashboard: "Painel",
    conversations: "Conversas",
    pipeline: "Pipeline",
    simulator: "Simulador",
    settings: "Configurações",
    logout: "Sair",
    volume: "Conversas",
    inbound: "Mensagens recebidas",
    handoffRate: "Taxa de handoff",
    responseTime: "Tempo médio de resposta",
    waiting: "Aguardando humano",
    qualified: "Leads qualificados",
    recent: "Conversas recentes",
    emptyConversations: "Nenhuma conversa ainda. Abra o simulador e envie a primeira mensagem.",
    emptyPipeline: "Nenhum lead no pipeline.",
    loading: "Carregando…",
    error: "Não foi possível carregar os dados.",
    retry: "Tentar de novo",
    takeover: "Assumir conversa",
    release: "Devolver à IA",
    resolve: "Encerrar",
    send: "Enviar",
    replyPlaceholder: "Escreva uma resposta…",
    qualification: "Qualificação da IA",
    intent: "Intenção",
    budget: "Orçamento",
    timeline: "Prazo",
    score: "Pontuação",
    summary: "Resumo",
    source: "Fonte",
    stage: "Etapa",
    phoneLike: "Cliente no WhatsApp",
    simulatorHelp: "Converse como um cliente. O resultado aparece no painel em tempo real.",
    customerName: "Nome do cliente",
    customerPhone: "Telefone",
    forceFailure: "Simular falha da IA",
    messagePlaceholder: "Digite uma mensagem…",
    save: "Salvar alterações",
    saved: "Configurações salvas.",
    adminOnly: "Somente administradores podem alterar o comportamento do agente.",
    integrations: "Integrações ativas",
    channel: "Canal",
    ai: "IA",
    crm: "CRM",
    integrationSimulator: "Simulador",
    integrationWhatsapp: "WhatsApp Cloud API",
    integrationDemoAgent: "Agente de demonstração",
    integrationOpenAi: "API compatível com OpenAI",
    integrationSimulatedCrm: "CRM simulado",
    integrationChatwoot: "Chatwoot",
    noIntent: "Sem intenção",
    language: "English",
    open: "Aberta",
    waitingHuman: "Handoff",
    assigned: "Assumida",
    resolved: "Encerrada",
    all: "Todas",
    new: "Novo",
    qualifying: "Qualificando",
    handoff: "Handoff",
    won: "Ganho",
    lost: "Perdido",
    businessName: "Nome do negócio",
    greeting: "Saudação inicial",
    threshold: "Limiar de qualificação",
    maxTurns: "Máximo de turnos da IA",
    timeout: "Timeout da IA (ms)",
    retries: "Tentativas da IA",
    handoffOnFailure: "Encaminhar para humano se a IA falhar",
    ms: "ms",
    volumeChart: "Volume nos últimos 7 dias",
    stageChart: "Leads por etapa",
    liveQualification: "Qualificação ao vivo",
    waitingQualification: "A qualificação aparece aqui depois da primeira mensagem.",
    adminRole: "Admin",
    agentRole: "Agente",
    points: "pontos",
    loginFiction: "Ateliê Lume · dados fictícios",
    loginStory: "Uma mensagem chega, a IA qualifica intenção, orçamento e prazo, o lead entra no pipeline e um humano assume quando a conversa está pronta ou travada.",
  },
  en: {
    product: "Atende",
    tagline: "WhatsApp customer service with AI qualification",
    demoNote: "Personal demo",
    loginTitle: "Sign in",
    loginSubtitle: "Use a demo account to explore the full flow.",
    email: "Email",
    password: "Password",
    enter: "Sign in",
    loggingIn: "Signing in…",
    demoAdmin: "Admin: admin@atende.demo",
    demoAgent: "Agent: agente@atende.demo",
    demoPassword: "Password: AtendeDemo!2026",
    dashboard: "Dashboard",
    conversations: "Conversations",
    pipeline: "Pipeline",
    simulator: "Simulator",
    settings: "Settings",
    logout: "Log out",
    volume: "Conversations",
    inbound: "Inbound messages",
    handoffRate: "Handoff rate",
    responseTime: "Average response time",
    waiting: "Waiting for a human",
    qualified: "Qualified leads",
    recent: "Recent conversations",
    emptyConversations: "No conversations yet. Open the simulator and send the first message.",
    emptyPipeline: "No leads in the pipeline.",
    loading: "Loading…",
    error: "Could not load data.",
    retry: "Try again",
    takeover: "Take over",
    release: "Return to AI",
    resolve: "Resolve",
    send: "Send",
    replyPlaceholder: "Write a reply…",
    qualification: "AI qualification",
    intent: "Intent",
    budget: "Budget",
    timeline: "Timeline",
    score: "Score",
    summary: "Summary",
    source: "Source",
    stage: "Stage",
    phoneLike: "Customer on WhatsApp",
    simulatorHelp: "Chat as a customer. The result appears on the dashboard.",
    customerName: "Customer name",
    customerPhone: "Phone",
    forceFailure: "Simulate AI failure",
    messagePlaceholder: "Type a message…",
    save: "Save changes",
    saved: "Settings saved.",
    adminOnly: "Only administrators can change agent behavior.",
    integrations: "Active integrations",
    channel: "Channel",
    ai: "AI",
    crm: "CRM",
    integrationSimulator: "Simulator",
    integrationWhatsapp: "WhatsApp Cloud API",
    integrationDemoAgent: "Demo agent",
    integrationOpenAi: "OpenAI-compatible API",
    integrationSimulatedCrm: "Simulated CRM",
    integrationChatwoot: "Chatwoot",
    noIntent: "No intent",
    language: "Português",
    open: "Open",
    waitingHuman: "Handoff",
    assigned: "Assigned",
    resolved: "Resolved",
    all: "All",
    new: "New",
    qualifying: "Qualifying",
    handoff: "Handoff",
    won: "Won",
    lost: "Lost",
    businessName: "Business name",
    greeting: "Opening greeting",
    threshold: "Qualification threshold",
    maxTurns: "Max AI turns",
    timeout: "AI timeout (ms)",
    retries: "AI retries",
    handoffOnFailure: "Hand off to a human if the AI fails",
    ms: "ms",
    volumeChart: "Volume over the last 7 days",
    stageChart: "Leads by stage",
    liveQualification: "Live qualification",
    waitingQualification: "Qualification appears here after the first message.",
    adminRole: "Admin",
    agentRole: "Agent",
    points: "points",
    loginFiction: "Ateliê Lume · fictional data",
    loginStory: "A message arrives, the AI qualifies intent, budget, and timeline, the lead enters the pipeline, and a person takes over when the conversation is ready or stuck.",
  },
} as const;

type Dictionary = { [K in keyof (typeof dictionaries)["pt-BR"]]: string };

const I18nContext = createContext<{
  locale: Locale;
  t: Dictionary;
  toggle: () => void;
} | null>(null);

export function I18nProvider({ children }: { children: ReactNode }) {
  const [locale, setLocale] = useState<Locale>("pt-BR");

  useEffect(() => {
    const stored = window.localStorage.getItem("atende.locale");
    if (stored === "en" || stored === "pt-BR") {
      setLocale(stored);
      document.documentElement.lang = stored;
    }
  }, []);

  const value = useMemo(
    () => ({
      locale,
      t: dictionaries[locale],
      toggle: () => {
        const next = locale === "pt-BR" ? "en" : "pt-BR";
        window.localStorage.setItem("atende.locale", next);
        document.documentElement.lang = next;
        setLocale(next);
      },
    }),
    [locale],
  );

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() {
  const ctx = useContext(I18nContext);
  if (!ctx) {
    throw new Error("I18nProvider missing");
  }
  return ctx;
}
