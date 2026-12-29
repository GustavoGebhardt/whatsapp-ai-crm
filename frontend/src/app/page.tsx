"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { EmptyState, ErrorState, LoadingState } from "@/components/States";
import { api } from "@/lib/api";
import { formatTime, statusLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { ConversationSummary, Kpis } from "@/lib/types";

export default function DashboardPage() {
  const { t, locale } = useI18n();
  const [kpis, setKpis] = useState<Kpis | null>(null);
  const [conversations, setConversations] = useState<ConversationSummary[] | null>(null);
  const [error, setError] = useState(false);

  const load = useCallback(() => {
    setError(false);
    Promise.all([api<Kpis>("/api/dashboard/kpis"), api<ConversationSummary[]>("/api/conversations")])
      .then(([nextKpis, nextConversations]) => {
        setKpis(nextKpis);
        setConversations(nextConversations);
      })
      .catch(() => setError(true));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <AppShell>
      <header className="mb-8">
        <p className="text-xs uppercase tracking-[0.18em] text-moss">{t.demoNote}</p>
        <h1 className="serif mt-2 text-4xl">{t.dashboard}</h1>
      </header>
      {error ? <ErrorState onRetry={load} /> : null}
      {!error && (!kpis || !conversations) ? <LoadingState /> : null}
      {kpis ? (
        <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          <KpiCard label={t.volume} value={String(kpis.conversations)} />
          <KpiCard label={t.inbound} value={String(kpis.inboundMessages)} />
          <KpiCard label={t.handoffRate} value={`${kpis.handoffRatePercent}%`} />
          <KpiCard label={t.responseTime} value={`${kpis.averageResponseMs} ${t.ms}`} />
          <KpiCard label={t.waiting} value={String(kpis.waitingHuman)} />
          <KpiCard label={t.qualified} value={String(kpis.qualifiedLeads)} />
        </section>
      ) : null}
      {conversations ? (
        <section className="mt-10">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="serif text-2xl">{t.recent}</h2>
            <Link href="/simulador" className="text-sm text-moss">
              {t.simulator}
            </Link>
          </div>
          {conversations.length === 0 ? (
            <EmptyState message={t.emptyConversations} />
          ) : (
            <div className="overflow-hidden rounded-2xl border border-line bg-paper">
              {conversations.slice(0, 6).map((conversation) => (
                <Link
                  key={conversation.id}
                  href={`/conversas/${conversation.id}`}
                  className="flex items-center justify-between gap-4 border-b border-line px-5 py-4 last:border-b-0 hover:bg-sand/60"
                >
                  <div>
                    <p className="font-medium">{conversation.customerName ?? conversation.customerPhone}</p>
                    <p className="mt-1 line-clamp-1 text-sm text-ink-soft">{conversation.lastMessagePreview}</p>
                  </div>
                  <div className="shrink-0 whitespace-nowrap text-right text-xs text-ink-soft">
                    <p>{statusLabel(conversation.status, locale)}</p>
                    <p className="mt-1">{formatTime(conversation.lastMessageAt, locale)}</p>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>
      ) : null}
    </AppShell>
  );
}

function KpiCard({ label, value }: { label: string; value: string }) {
  return (
    <article className="rounded-2xl border border-line bg-paper p-5">
      <p className="text-sm text-ink-soft">{label}</p>
      <p className="serif mt-3 text-4xl">{value}</p>
    </article>
  );
}
