"use client";

import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { useParams } from "next/navigation";
import { AppShell } from "@/components/AppShell";
import { ErrorState, LoadingState } from "@/components/States";
import { api } from "@/lib/api";
import { budgetLabel, formatTime, intentLabel, senderLabel, sourceLabel, stageLabel, timelineLabel } from "@/lib/format";
import { Avatar } from "@/components/Avatar";
import { StatusBadge } from "@/components/StatusBadge";
import { useI18n } from "@/lib/i18n";
import type { ConversationDetail } from "@/lib/types";

export default function ConversationDetailPage() {
  const params = useParams<{ id: string }>();
  const { t, locale } = useI18n();
  const [detail, setDetail] = useState<ConversationDetail | null>(null);
  const [error, setError] = useState(false);
  const [reply, setReply] = useState("");
  const [pending, setPending] = useState(false);
  const scroller = useRef<HTMLDivElement>(null);

  const load = useCallback(() => {
    setError(false);
    api<ConversationDetail>(`/api/conversations/${params.id}`)
      .then(setDetail)
      .catch(() => setError(true));
  }, [params.id]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    scroller.current?.scrollTo({ top: scroller.current.scrollHeight });
  }, [detail]);

  async function act(path: string) {
    setPending(true);
    try {
      await api(`/api/conversations/${params.id}/${path}`, { method: "POST" });
      load();
    } finally {
      setPending(false);
    }
  }

  async function sendReply(event: FormEvent) {
    event.preventDefault();
    if (!reply.trim()) {
      return;
    }
    setPending(true);
    try {
      await api(`/api/conversations/${params.id}/messages`, {
        method: "POST",
        body: JSON.stringify({ body: reply }),
      });
      setReply("");
      load();
    } finally {
      setPending(false);
    }
  }

  return (
    <AppShell>
      {error ? <ErrorState onRetry={load} /> : null}
      {!error && !detail ? <LoadingState /> : null}
      {detail ? (
        <div className="grid gap-6 xl:grid-cols-[1.4fr_0.8fr]">
          <section className="rounded-3xl border border-line bg-paper">
            <header className="flex flex-wrap items-start justify-between gap-4 border-b border-line px-6 py-5">
              <div className="flex items-start gap-3">
                <Avatar name={detail.conversation.customerName} phone={detail.conversation.customerPhone} />
                <div>
                  <h1 className="serif text-3xl">
                    {detail.conversation.customerName ?? detail.conversation.customerPhone}
                  </h1>
                  <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-ink-soft">
                    <span>{detail.conversation.customerPhone}</span>
                    <StatusBadge status={detail.conversation.status} locale={locale} />
                  </p>
                </div>
              </div>
              <div className="flex flex-wrap gap-2">
                {detail.conversation.status !== "ASSIGNED" && detail.conversation.status !== "RESOLVED" ? (
                  <button
                    type="button"
                    disabled={pending}
                    onClick={() => act("takeover")}
                    className="rounded-full bg-moss px-4 py-2 text-sm text-white"
                  >
                    {t.takeover}
                  </button>
                ) : null}
                {detail.conversation.status === "ASSIGNED" ? (
                  <button
                    type="button"
                    disabled={pending}
                    onClick={() => act("release")}
                    className="rounded-full border border-line px-4 py-2 text-sm"
                  >
                    {t.release}
                  </button>
                ) : null}
                {detail.conversation.status !== "RESOLVED" ? (
                  <button
                    type="button"
                    disabled={pending}
                    onClick={() => act("resolve")}
                    className="rounded-full border border-line px-4 py-2 text-sm"
                  >
                    {t.resolve}
                  </button>
                ) : null}
              </div>
            </header>
            <div ref={scroller} className="flex max-h-[58vh] flex-col gap-3 overflow-y-auto px-6 py-5">
              {detail.messages.map((message) => (
                <article
                  key={message.id}
                  className={`max-w-[80%] rounded-2xl px-4 py-3 text-sm ${
                    message.direction === "IN" ? "bg-sand" : "ml-auto bg-moss text-white"
                  }`}
                >
                  <p className={`text-xs ${message.direction === "IN" ? "text-ink-soft" : "text-white/70"}`}>
                    {senderLabel(message.senderType, message.senderName, locale)} · {formatTime(message.createdAt, locale)}
                  </p>
                  <p className="mt-1 leading-6">{message.body}</p>
                </article>
              ))}
            </div>
            {detail.conversation.status === "ASSIGNED" ? (
              <form onSubmit={sendReply} className="flex gap-2 border-t border-line p-4">
                <input
                  className="flex-1 rounded-full border border-line bg-cream px-4 py-2"
                  value={reply}
                  onChange={(e) => setReply(e.target.value)}
                  placeholder={t.replyPlaceholder}
                />
                <button type="submit" disabled={pending} className="rounded-full bg-ink px-4 py-2 text-sm text-cream">
                  {t.send}
                </button>
              </form>
            ) : null}
          </section>
          <aside className="rounded-3xl border border-line bg-paper p-6">
            <h2 className="serif text-2xl">{t.qualification}</h2>
            {detail.lead ? (
              <dl className="mt-5 space-y-3 text-sm">
                <Row label={t.intent} value={intentLabel(detail.lead.intent, locale)} />
                <Row label={t.budget} value={budgetLabel(detail.lead.budget, locale)} />
                <Row label={t.timeline} value={timelineLabel(detail.lead.timeline, locale)} />
                <Row label={t.score} value={detail.lead.score == null ? null : `${detail.lead.score} ${t.points}`} />
                <Row label={t.stage} value={stageLabel(detail.lead.stage, locale)} />
                <Row label={t.source} value={sourceLabel(detail.lead.qualificationSource, locale)} />
                <div>
                  <dt className="text-ink-soft">{t.summary}</dt>
                  <dd className="mt-1 leading-6">{detail.lead.summary ?? "—"}</dd>
                </div>
              </dl>
            ) : (
              <p className="mt-4 text-sm text-ink-soft">—</p>
            )}
          </aside>
        </div>
      ) : null}
    </AppShell>
  );
}

function Row({ label, value }: { label: string; value: string | null }) {
  return (
    <div className="flex items-center justify-between gap-4 border-b border-line pb-2">
      <dt className="text-ink-soft">{label}</dt>
      <dd>{value ?? "—"}</dd>
    </div>
  );
}
