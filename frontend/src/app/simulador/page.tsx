"use client";

import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { api } from "@/lib/api";
import { budgetLabel, intentLabel, sourceLabel, stageLabel, timelineLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { ConversationDetail } from "@/lib/types";

export default function SimulatorPage() {
  const { t, locale } = useI18n();
  const [name, setName] = useState("Ana Ferreira");
  const [phone, setPhone] = useState("+5511999000456");
  const [body, setBody] = useState("");
  const [forceAiFailure, setForceAiFailure] = useState(false);
  const [thread, setThread] = useState<ConversationDetail | null>(null);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const scroller = useRef<HTMLDivElement>(null);

  const refresh = useCallback(() => {
    api<ConversationDetail | null>(`/api/simulator/thread?phone=${encodeURIComponent(phone)}`)
      .then((data) => setThread(data))
      .catch(() => setThread(null));
  }, [phone]);

  useEffect(() => {
    refresh();
    const timer = window.setInterval(refresh, 2500);
    return () => window.clearInterval(timer);
  }, [refresh]);

  useEffect(() => {
    scroller.current?.scrollTo({ top: scroller.current.scrollHeight });
  }, [thread]);

  async function send(event: FormEvent) {
    event.preventDefault();
    if (!body.trim()) {
      return;
    }
    setPending(true);
    setError(null);
    try {
      await api("/api/simulator/messages", {
        method: "POST",
        body: JSON.stringify({
          phone,
          name,
          body,
          clientMessageId: crypto.randomUUID(),
          forceAiFailure,
          locale,
        }),
      });
      setBody("");
      setForceAiFailure(false);
      refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : t.error);
    } finally {
      setPending(false);
    }
  }

  return (
    <AppShell>
      <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_340px_300px]">
        <section>
          <h1 className="serif text-4xl">{t.simulator}</h1>
          <p className="mt-3 max-w-xl text-ink-soft">{t.simulatorHelp}</p>
          <div className="mt-6 grid gap-4 sm:grid-cols-2">
            <label className="text-sm">
              {t.customerName}
              <input
                className="mt-2 w-full rounded-xl border border-line bg-paper px-3 py-2"
                value={name}
                onChange={(e) => setName(e.target.value)}
              />
            </label>
            <label className="text-sm">
              {t.customerPhone}
              <input
                className="mt-2 w-full rounded-xl border border-line bg-paper px-3 py-2"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
              />
            </label>
          </div>
          <label className="mt-4 flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={forceAiFailure}
              onChange={(e) => setForceAiFailure(e.target.checked)}
            />
            {t.forceFailure}
          </label>
        </section>
        <div className="mx-auto w-[340px] max-w-full shrink-0 overflow-hidden rounded-[2.4rem] border-[10px] border-ink bg-[#0e1a16] p-2 shadow-xl">
          <div className="overflow-hidden rounded-[1.7rem] bg-[#efe7d8]">
            <div className="bg-moss-deep px-4 py-4 text-white">
              <p className="text-xs uppercase tracking-[0.16em] text-gold">{t.phoneLike}</p>
              <p className="mt-1 font-medium">Ateliê Lume</p>
            </div>
            <div className="flex h-[460px] flex-col">
              <div ref={scroller} className="min-h-0 flex-1 space-y-2 overflow-y-auto overflow-x-hidden px-3 py-3">
                {(thread?.messages ?? []).filter((message) => message.senderType !== "SYSTEM").map((message) => (
                  <div
                    key={message.id}
                    className={`max-w-[85%] break-words rounded-2xl px-3 py-2 text-sm ${
                      message.direction === "IN" ? "ml-auto bg-[#d9fdd3] text-ink" : "bg-white text-ink"
                    }`}
                  >
                    {message.body}
                  </div>
                ))}
              </div>
              <form onSubmit={send} className="flex min-w-0 gap-2 border-t border-black/5 bg-white p-2">
                <input
                  className="min-w-0 flex-1 rounded-full bg-sand px-3 py-2 text-sm"
                  value={body}
                  onChange={(e) => setBody(e.target.value)}
                  placeholder={t.messagePlaceholder}
                />
                <button
                  type="submit"
                  disabled={pending}
                  className="rounded-full bg-moss px-3 py-2 text-sm text-white"
                >
                  {t.send}
                </button>
              </form>
            </div>
          </div>
        </div>
        <aside className="rounded-3xl border border-line bg-paper p-5">
          <h2 className="serif text-2xl">{t.liveQualification}</h2>
          {thread?.lead ? (
            <dl className="mt-4 space-y-3 text-sm">
              <LiveRow label={t.intent} value={intentLabel(thread.lead.intent, locale)} />
              <LiveRow label={t.budget} value={budgetLabel(thread.lead.budget, locale)} />
              <LiveRow label={t.timeline} value={timelineLabel(thread.lead.timeline, locale)} />
              <LiveRow label={t.score} value={thread.lead.score == null ? null : `${thread.lead.score} ${t.points}`} />
              <LiveRow label={t.stage} value={stageLabel(thread.lead.stage, locale)} />
              <LiveRow label={t.source} value={sourceLabel(thread.lead.qualificationSource, locale)} />
              <div>
                <dt className="text-ink-soft">{t.summary}</dt>
                <dd className="mt-1 leading-6">{thread.lead.summary ?? "—"}</dd>
              </div>
            </dl>
          ) : (
            <p className="mt-4 text-sm leading-6 text-ink-soft">{t.waitingQualification}</p>
          )}
        </aside>
      </div>
      {error ? <p className="mt-4 text-sm text-danger">{error}</p> : null}
    </AppShell>
  );
}

function LiveRow({ label, value }: { label: string; value: string | null }) {
  return (
    <div className="flex items-center justify-between gap-3 border-b border-line pb-2">
      <dt className="text-ink-soft">{label}</dt>
      <dd>{value ?? "—"}</dd>
    </div>
  );
}
