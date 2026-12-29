"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { Avatar } from "@/components/Avatar";
import { EmptyState, ErrorState, LoadingState } from "@/components/States";
import { StatusBadge } from "@/components/StatusBadge";
import { api } from "@/lib/api";
import { formatTime, statusLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { ConversationStatus, ConversationSummary } from "@/lib/types";

const filters: Array<ConversationStatus | "ALL"> = ["ALL", "OPEN", "WAITING_HUMAN", "ASSIGNED", "RESOLVED"];

export default function ConversationsPage() {
  const { t, locale } = useI18n();
  const [status, setStatus] = useState<(typeof filters)[number]>("ALL");
  const [items, setItems] = useState<ConversationSummary[] | null>(null);
  const [error, setError] = useState(false);

  const load = useCallback(() => {
    setError(false);
    const query = status === "ALL" ? "" : `?status=${status}`;
    api<ConversationSummary[]>(`/api/conversations${query}`)
      .then(setItems)
      .catch(() => setError(true));
  }, [status]);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <AppShell>
      <h1 className="serif text-4xl">{t.conversations}</h1>
      <div className="mt-6 flex flex-wrap gap-2">
        {filters.map((filter) => (
          <button
            key={filter}
            type="button"
            onClick={() => setStatus(filter)}
            className={`rounded-full px-3 py-1 text-sm ${
              status === filter ? "bg-ink text-cream" : "border border-line bg-paper"
            }`}
          >
            {filter === "ALL" ? t.all : statusLabel(filter, locale)}
          </button>
        ))}
      </div>
      <div className="mt-6">
        {error ? <ErrorState onRetry={load} /> : null}
        {!error && !items ? <LoadingState /> : null}
        {items && items.length === 0 ? <EmptyState message={t.emptyConversations} /> : null}
        {items && items.length > 0 ? (
          <div className="overflow-hidden rounded-2xl border border-line bg-paper">
            {items.map((conversation) => (
              <Link
                key={conversation.id}
                href={`/conversas/${conversation.id}`}
                className="grid gap-2 border-b border-line px-5 py-4 last:border-b-0 hover:bg-sand/60 sm:grid-cols-[1fr_auto]"
              >
                <div className="flex items-start gap-3">
                  <Avatar name={conversation.customerName} phone={conversation.customerPhone} size="sm" />
                  <div>
                    <p className="font-medium">
                      {conversation.customerName ?? conversation.customerPhone}
                      {conversation.unreadCount > 0 ? (
                        <span className="ml-2 rounded-full bg-clay px-2 py-0.5 text-xs text-white">
                          {conversation.unreadCount}
                        </span>
                      ) : null}
                    </p>
                    <p className="mt-1 text-sm text-ink-soft">{conversation.lastMessagePreview}</p>
                  </div>
                </div>
                <div className="text-sm text-ink-soft sm:text-right">
                  <StatusBadge status={conversation.status} locale={locale} />
                  <p className="mt-2">{formatTime(conversation.lastMessageAt, locale)}</p>
                </div>
              </Link>
            ))}
          </div>
        ) : null}
      </div>
    </AppShell>
  );
}
