"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { Avatar } from "@/components/Avatar";
import { StageChart, VolumeChart } from "@/components/DashboardCharts";
import { EmptyState, ErrorState, LoadingState } from "@/components/States";
import { StatusBadge } from "@/components/StatusBadge";
import { api } from "@/lib/api";
import { formatTime } from "@/lib/format";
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
      <header className="mb-6 flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="serif text-4xl">{t.dashboard}</h1>
          <p className="mt-2 text-sm text-ink-soft">Ateliê Lume</p>
        </div>
        <Link href="/simulador" className="text-sm text-moss">
          {t.simulator}
        </Link>
      </header>
      {error ? <ErrorState onRetry={load} /> : null}
      {!error && (!kpis || !conversations) ? <LoadingState /> : null}
      {kpis ? (
        <section className="grid grid-cols-2 gap-3 xl:grid-cols-3">
          <KpiCard label={t.volume} value={String(kpis.conversations)} />
          <KpiCard label={t.inbound} value={String(kpis.inboundMessages)} />
          <KpiCard label={t.handoffRate} value={`${kpis.handoffRatePercent}%`} />
          <KpiCard label={t.responseTime} value={`${kpis.averageResponseMs} ${t.ms}`} />
          <KpiCard label={t.waiting} value={String(kpis.waitingHuman)} />
          <KpiCard label={t.qualified} value={String(kpis.qualifiedLeads)} />
        </section>
      ) : null}
      {kpis ? (
        <section className="mt-6 grid gap-4 xl:grid-cols-[1.3fr_0.7fr]">
          <VolumeChart points={kpis.volumeByDay} locale={locale} title={t.volumeChart} />
          <StageChart pipeline={kpis.pipeline} locale={locale} title={t.stageChart} />
        </section>
      ) : null}
      {conversations ? (
        <section className="mt-8">
          <h2 className="serif text-2xl">{t.recent}</h2>
          {conversations.length === 0 ? (
            <div className="mt-4">
              <EmptyState message={t.emptyConversations} />
            </div>
          ) : (
            <div className="mt-4 overflow-hidden rounded-2xl border border-line bg-paper">
              {conversations.slice(0, 10).map((conversation) => (
                <Link
                  key={conversation.id}
                  href={`/conversas/${conversation.id}`}
                  className="flex items-center gap-4 border-b border-line px-5 py-4 last:border-b-0 hover:bg-sand/60"
                >
                  <Avatar name={conversation.customerName} phone={conversation.customerPhone} />
                  <div className="min-w-0 flex-1">
                    <p className="font-medium">{conversation.customerName ?? conversation.customerPhone}</p>
                    <p className="mt-1 line-clamp-1 text-sm text-ink-soft">{conversation.lastMessagePreview}</p>
                  </div>
                  <div className="shrink-0 text-right">
                    <StatusBadge status={conversation.status} locale={locale} />
                    <p className="mt-2 text-xs text-ink-soft">{formatTime(conversation.lastMessageAt, locale)}</p>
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
    <article className="rounded-2xl border border-line bg-paper px-3 py-3 sm:px-4 sm:py-4">
      <p className="text-sm text-ink-soft">{label}</p>
      <p className="serif mt-1 text-2xl sm:mt-2 sm:text-3xl">{value}</p>
    </article>
  );
}
