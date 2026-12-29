"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { Avatar } from "@/components/Avatar";
import { EmptyState, ErrorState, LoadingState } from "@/components/States";
import { api } from "@/lib/api";
import { intentLabel, stageLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { Lead, LeadStage } from "@/lib/types";

const stages: LeadStage[] = ["NEW", "QUALIFYING", "QUALIFIED", "HANDOFF", "WON", "LOST"];

export default function PipelinePage() {
  const { t, locale } = useI18n();
  const [leads, setLeads] = useState<Lead[] | null>(null);
  const [error, setError] = useState(false);

  const load = useCallback(() => {
    setError(false);
    api<Lead[]>("/api/leads")
      .then(setLeads)
      .catch(() => setError(true));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function move(id: string, stage: LeadStage) {
    await api(`/api/leads/${id}/stage`, {
      method: "PATCH",
      body: JSON.stringify({ stage }),
    });
    load();
  }

  return (
    <AppShell>
      <h1 className="serif text-4xl">{t.pipeline}</h1>
      <div className="mt-6">
        {error ? <ErrorState onRetry={load} /> : null}
        {!error && !leads ? <LoadingState /> : null}
        {leads && leads.length === 0 ? <EmptyState message={t.emptyPipeline} /> : null}
        {leads && leads.length > 0 ? (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-6">
            {stages.map((stage) => (
              <section key={stage} className="min-w-0 rounded-2xl border border-line bg-sand/50 p-2">
                <h2 className="px-1 text-sm font-medium">{stageLabel(stage, locale)}</h2>
                <div className="mt-3 space-y-2">
                  {leads
                    .filter((lead) => lead.stage === stage)
                    .map((lead) => (
                      <article key={lead.id} className="min-w-0 rounded-2xl border border-line bg-paper p-2">
                        <div className="flex items-center gap-2">
                          <Avatar name={lead.name} phone={lead.phone} size="sm" />
                          <Link href={`/conversas/${lead.conversationId}`} className="truncate text-sm font-medium">
                            {lead.name ?? lead.phone}
                          </Link>
                        </div>
                        <p className="mt-2 truncate text-xs text-ink-soft">
                          {intentLabel(lead.intent, locale) ?? t.noIntent} · {lead.score ?? "—"} {lead.score == null ? "" : t.points}
                        </p>
                        <select
                          className="mt-2 w-full rounded-lg border border-line bg-cream px-1 py-1 text-[11px]"
                          value={lead.stage}
                          onChange={(e) => move(lead.id, e.target.value as LeadStage)}
                        >
                          {stages.map((option) => (
                            <option key={option} value={option}>
                              {stageLabel(option, locale)}
                            </option>
                          ))}
                        </select>
                      </article>
                    ))}
                </div>
              </section>
            ))}
          </div>
        ) : null}
      </div>
    </AppShell>
  );
}
