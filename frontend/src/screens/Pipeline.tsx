"use client";

import Link from "next/link";
import { useEffect, useRef, useState, type DragEvent } from "react";
import { LeadFacts } from "@/components/LeadFacts";
import { ActionError, NoData, StaleNotice } from "@/components/States";
import { api } from "@/lib/api";
import { phoneLabel, stageLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { Lead, LeadStage } from "@/lib/types";
import { useAction, useLive } from "@/lib/useLive";

const STAGES: LeadStage[] = ["NEW", "QUALIFYING", "QUALIFIED", "HANDOFF", "WON", "LOST"];

const leadName = (lead: Lead) => lead.name ?? phoneLabel(lead.phone);
const nameId = (id: string) => `lead-${id}`;
/** From reading size at 30 points to a headline at 90. */
const nameSize = (score: number | null) => 1.0625 + Math.min(1, Math.max(0, ((score ?? 0) - 30) / 60)) * 1.4375;

export function Pipeline() {
  const { t, locale } = useI18n();
  const { data: leads, error, refresh, replace } = useLive<Lead[]>("/api/leads", 10_000);
  const { run, error: moveError } = useAction();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [over, setOver] = useState<LeadStage | null>(null);

  if (!leads) {
    return <div className="gutter"><NoData error={error} onRetry={refresh} /></div>;
  }
  const selected = leads.find((lead) => lead.id === selectedId) ?? null;

  async function move(id: string, stage: LeadStage) {
    if (!leads || leads.find((lead) => lead.id === id)?.stage === stage) return;
    replace(leads.map((lead) => (lead.id === id ? { ...lead, stage } : lead)));
    await run(() => api(`/api/leads/${id}/stage`, { method: "PATCH", body: JSON.stringify({ stage }) }));
    refresh();
  }

  function close() {
    // Back to the name it was opened from.
    if (selectedId) document.getElementById(nameId(selectedId))?.focus();
    setSelectedId(null);
  }

  function drop(event: DragEvent, stage: LeadStage) {
    event.preventDefault();
    setOver(null);
    void move(event.dataTransfer.getData("text/plain"), stage);
  }

  return (
    <div className="gutter w-full pt-5 pb-16 md:pt-8">
      <h1 className="title">{t.pipelineTitle}</h1>
      <p className="mt-2 text-[1.0625rem] text-soft">{t.pipelineRule}</p>
      <StaleNotice error={error} />
      <ActionError error={moveError} />
      {leads.length === 0 ? (
        <p className="mt-8 border-t border-line py-10 text-soft">{t.emptyPipeline} <Link href="/simulador" className="link text-ink">{t.tryIt}</Link></p>
      ) : (
        <div className="mt-7 grid gap-x-16 lg:grid-cols-[minmax(0,1fr)_21rem]">
          <div className="border-b border-line">
            {STAGES.map((stage) => {
              const people = leads.filter((lead) => lead.stage === stage).sort((a, b) => (b.score ?? 0) - (a.score ?? 0));
              return (
                <section
                  key={stage}
                  className={`grid gap-x-8 gap-y-1 border-t border-line py-4 md:grid-cols-[11rem_minmax(0,1fr)] ${over === stage ? "bg-mint" : ""}`}
                  onDragOver={(event) => { event.preventDefault(); setOver(stage); }}
                  onDragLeave={() => setOver(null)}
                  onDrop={(event) => drop(event, stage)}
                >
                  <h2 className="font-semibold md:pt-1.5">{stageLabel(stage, locale)} <span className="ml-1 font-normal text-soft">{people.length}</span></h2>
                  {people.length === 0 && <p className="text-soft md:pt-1.5">{t.emptyStage}</p>}
                  <ul className="flex flex-wrap items-baseline gap-x-7 gap-y-1">
                    {people.map((lead) => (
                      <li key={lead.id}>
                        <button
                          id={nameId(lead.id)}
                          type="button"
                          draggable
                          onDragStart={(event) => { event.dataTransfer.setData("text/plain", lead.id); setSelectedId(lead.id); }}
                          onClick={() => setSelectedId(lead.id === selectedId ? null : lead.id)}
                          aria-pressed={lead.id === selectedId}
                          className={`flex min-h-10 items-baseline gap-1.5 text-left leading-tight wrap-anywhere font-medium tracking-[-0.035em] ${lead.id === selectedId ? "text-green" : "hover:text-green"}`}
                          style={{ fontSize: `${nameSize(lead.score)}rem` }}
                        >
                          <span className={lead.id === selectedId ? "underline decoration-2 underline-offset-[0.2em]" : ""}>{leadName(lead)}</span>
                          {lead.score !== null && <span className="text-[0.9375rem] font-normal tracking-normal text-soft">{lead.score}</span>}
                        </button>
                      </li>
                    ))}
                  </ul>
                </section>
              );
            })}
          </div>
          {selected
            ? <Details key={selected.id} lead={selected} onMove={(stage) => move(selected.id, stage)} onClose={close} />
            : <p className="max-w-[30ch] self-start pt-5 text-soft max-lg:hidden lg:sticky lg:top-20">{t.chooseLead}</p>}
        </div>
      )}
    </div>
  );
}

/** Beside the stages on a wide window; a sheet over the lower part of the screen on a phone. */
function Details({ lead, onMove, onClose }: { lead: Lead; onMove: (stage: LeadStage) => void; onClose: () => void }) {
  const { t, locale } = useI18n();
  const panel = useRef<HTMLElement>(null);

  // On a phone the panel covers the names, so the keyboard has to move into it.
  useEffect(() => panel.current?.focus({ preventScroll: true }), []);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => event.key === "Escape" && onClose();
    document.addEventListener("keydown", onKeyDown);
    return () => document.removeEventListener("keydown", onKeyDown);
  }, [onClose]);

  return (
    <aside
      ref={panel}
      tabIndex={-1}
      aria-label={leadName(lead)}
      className="row-in outline-none lg:sticky lg:top-20 lg:self-start lg:pt-4 max-lg:fixed max-lg:inset-x-0 max-lg:bottom-0 max-lg:z-30 max-lg:max-h-[82dvh] max-lg:overflow-y-auto max-lg:rounded-t-2xl max-lg:bg-ground max-lg:px-5 max-lg:pt-5 max-lg:pb-8 max-lg:shadow-[0_-12px_48px_rgb(13_33_24/0.22)]"
    >
      <div className="flex items-start justify-between gap-4">
        <h2 className="heading min-w-0 wrap-anywhere">{leadName(lead)}</h2>
        <button type="button" className="link text-soft" onClick={onClose}>{t.close}</button>
      </div>
      <LeadFacts lead={lead} />
      <label className="mt-2 block border-t border-line pt-4">
        <span className="text-soft">{t.moveTo}</span>
        <select className="input select mt-1.5" value={lead.stage} onChange={(event) => onMove(event.target.value as LeadStage)}>
          {STAGES.map((stage) => <option key={stage} value={stage}>{stageLabel(stage, locale)}</option>)}
        </select>
      </label>
      <Link href={`/conversas/${lead.conversationId}`} className="btn btn-main mt-4">{t.openConversation}</Link>
    </aside>
  );
}
