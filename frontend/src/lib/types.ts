export type Role = "ADMIN" | "AGENT";

export type User = {
  id: string;
  email: string;
  displayName: string;
  role: Role;
};

export type ConversationStatus = "OPEN" | "WAITING_HUMAN" | "ASSIGNED" | "RESOLVED";

export type ConversationSummary = {
  id: string;
  customerPhone: string;
  customerName: string | null;
  channel: string;
  status: ConversationStatus;
  aiPaused: boolean;
  assignedAgentId: string | null;
  assignedAgentName: string | null;
  lastMessagePreview: string | null;
  lastMessageAt: string | null;
  lastCustomerMessage: string | null;
  waitingSince: string | null;
  unreadCount: number;
};

export type MessageView = {
  id: string;
  direction: "IN" | "OUT";
  senderType: "CUSTOMER" | "AI" | "AGENT" | "SYSTEM";
  senderName: string;
  body: string;
  createdAt: string;
};

export type LeadStage = "NEW" | "QUALIFYING" | "QUALIFIED" | "HANDOFF" | "WON" | "LOST";

export type Lead = {
  id: string;
  conversationId: string;
  name: string | null;
  phone: string;
  intent: string | null;
  budget: string | null;
  timeline: string | null;
  score: number | null;
  summary: string | null;
  stage: LeadStage;
  qualified: boolean;
  qualificationSource: string | null;
  updatedAt: string;
};

export type ConversationDetail = {
  conversation: ConversationSummary;
  messages: MessageView[];
  lead: Lead | null;
};

export type Kpis = {
  conversations: number;
  inboundMessages: number;
  waitingHuman: number;
  assigned: number;
  handoffs: number;
  handoffRatePercent: number;
  averageResponseMs: number;
  qualifiedLeads: number;
  pipeline: Record<string, number>;
  volumeByDay: Array<{ day: string; conversations: number }>;
};

export type AgentSettings = {
  businessName: string;
  greeting: string;
  qualificationThreshold: number;
  maxAiTurns: number;
  aiTimeoutMs: number;
  aiMaxRetries: number;
  handoffOnAiFailure: boolean;
  updatedAt: string;
};

export type IntegrationStatus = {
  channel: string;
  ai: string;
  crm: string;
};

export type ApiError = {
  code: string;
  message: string;
};
