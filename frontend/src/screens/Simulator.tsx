"use client";

import Link from "next/link";
import { useRef, useState, type FormEvent } from "react";
import { LeadFacts } from "@/components/LeadFacts";
import { ActionError } from "@/components/States";
import { Thread } from "@/components/Thread";
import { api } from "@/lib/api";
import { useI18n } from "@/lib/i18n";
import type { ConversationDetail } from "@/lib/types";
import { useDebounced } from "@/lib/useDebounced";
import { useAction, useLive } from "@/lib/useLive";

export function Simulator() {
  const { t, locale } = useI18n();
  const [name, setName] = useState("Ana Ferreira");
  const [phone, setPhone] = useState("+5511999000456");
  const [body, setBody] = useState("");
  const [forceAiFailure, setForceAiFailure] = useState(false);
  const settledPhone = useDebounced(phone.trim());
  const thread = useLive<ConversationDetail | null>(
    settledPhone ? `/api/simulator/thread?phone=${encodeURIComponent(settledPhone)}` : null,
    2500,
  );
  const composer = useRef<HTMLFormElement>(null);
  const { run, pending, error } = useAction();
  const messages = (thread.data?.messages ?? []).filter((message) => message.senderType !== "SYSTEM");

  async function send(event: FormEvent) {
    event.preventDefault();
    if (!body.trim()) return;
    const sent = await run(() =>
      api("/api/simulator/messages", {
        method: "POST",
        body: JSON.stringify({ phone, name, body, clientMessageId: crypto.randomUUID(), forceAiFailure, locale }),
      }),
    );
    if (!sent) return;
    // The next message may already be half written.
    setBody((current) => (current === body ? "" : current));
    setForceAiFailure(false);
    thread.refresh();
  }

  return (
    <div className="gutter grid w-full gap-x-20 lg:flex-1 gap-y-10 pt-5 md:pt-8 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <section className="flex min-w-0 flex-col">
        <h1 className="title">{t.simulatorTitle}</h1>
        <p className="mt-2 max-w-[60ch] text-[1.0625rem] text-soft">{t.simulatorRule}</p>
        <Thread messages={messages} composer={composer} className={messages.length ? "mt-6 flex-1 pb-4" : "mt-4"} />
        <form ref={composer} onSubmit={send} className="sticky bottom-0 z-10 bg-ground pt-2 pb-5 max-md:bottom-[calc(3.75rem+env(safe-area-inset-bottom))] max-md:pb-3">
          <ActionError error={error ?? thread.error} />
          <div className="flex gap-2 overflow-x-auto pb-3 md:flex-wrap" role="group" aria-label={t.suggestions}>
            {t.samples.map((sample) => (
              <button key={sample} type="button" className="btn btn-line shrink-0" onClick={() => setBody(sample)}>{sample}</button>
            ))}
          </div>
          <div className="flex items-end gap-3">
            <input className="input !min-h-12 !rounded-3xl !px-5" maxLength={4000} placeholder={t.messagePlaceholder} aria-label={t.messagePlaceholder} value={body} onChange={(event) => setBody(event.target.value)} />
            <button type="submit" className="btn btn-main !min-h-12" disabled={pending || !body.trim()}>{t.send}</button>
          </div>
        </form>
      </section>
      <aside className="pb-10 lg:sticky lg:top-24 lg:self-start">
        <h2 className="heading">{t.you}</h2>
        <div className="mt-3 grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
          <label className="block">
            <span className="text-soft">{t.customerName}</span>
            <input className="input mt-1" maxLength={120} value={name} onChange={(event) => setName(event.target.value)} />
          </label>
          <label className="block">
            <span className="text-soft">{t.customerPhone}</span>
            <input className="input mt-1" type="tel" maxLength={20} required value={phone} onChange={(event) => setPhone(event.target.value)} />
          </label>
        </div>
        <label className="mt-3 flex min-h-11 items-center gap-3">
          <input type="checkbox" className="size-5 shrink-0 accent-green" checked={forceAiFailure} onChange={(event) => setForceAiFailure(event.target.checked)} />
          {t.forceFailure}
        </label>
        <div className="mt-7">
          <h2 className="heading">{t.understood}</h2>
          <LeadFacts lead={thread.data?.lead ?? null} />
        </div>
        {thread.data?.conversation.status === "WAITING_HUMAN" && (
          <p className="mt-4 rounded-xl bg-mint px-4 py-3" role="status">
            {t.seeInQueue} <Link href={`/conversas/${thread.data.conversation.id}`} className="link">{t.openThere}</Link>
          </p>
        )}
      </aside>
    </div>
  );
}
