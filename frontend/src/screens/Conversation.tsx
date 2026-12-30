"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useRef, useState, type FormEvent, type KeyboardEvent } from "react";
import { LeadFacts } from "@/components/LeadFacts";
import { ActionError, NoData, StaleNotice } from "@/components/States";
import { Thread } from "@/components/Thread";
import { api } from "@/lib/api";
import { customerLabel, phoneLabel, statusLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { useInbox } from "@/lib/inbox";
import type { ConversationDetail, ConversationSummary } from "@/lib/types";
import { useAction, useLive } from "@/lib/useLive";
import { duration, useNow, waitingLine } from "@/lib/waiting";

export function Conversation() {
  const { id } = useParams<{ id: string }>();
  const { t, locale } = useI18n();
  const now = useNow();
  const { data, error, refresh } = useLive<ConversationDetail>(`/api/conversations/${id}`, 4000);
  const inbox = useInbox();
  const action = useAction();
  const composer = useRef<HTMLDivElement>(null);

  if (!data) {
    return <div className="gutter"><NoData error={error} onRetry={refresh} /></div>;
  }
  const { conversation, messages, lead } = data;
  const { status, waitingSince } = conversation;

  async function post(path: string, body?: object) {
    const done = await action.run(() =>
      api(`/api/conversations/${id}/${path}`, { method: "POST", body: body && JSON.stringify(body) }),
    );
    refresh();
    inbox.refresh();
    return done;
  }

  return (
    <div className="gutter grid w-full flex-1 gap-x-20 gap-y-10 pt-3 md:pt-6 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <section className="flex min-w-0 flex-col">
        <Link href="/conversas" className="link self-start text-soft">{t.back}</Link>
        {/* Stays in sight: whoever answers has to see who they are answering. */}
        <header className="sticky top-14 z-10 mb-4 flex flex-wrap items-center justify-between gap-x-8 gap-y-2 border-b border-line bg-ground py-3 md:top-17">
          <div className="min-w-0">
            <h1 className="line-clamp-1 text-[1.625rem] leading-tight font-medium tracking-[-0.035em] wrap-anywhere md:text-[2rem]">{customerLabel(conversation)}</h1>
            <p className="text-soft">
              {phoneLabel(conversation.customerPhone)}, {status === "WAITING_HUMAN" && waitingSince
                ? t.waitingFor(duration(now - Date.parse(waitingSince), locale))
                : statusLabel(status, locale).toLocaleLowerCase(locale).replace(/\b(ia|ai)\b/, (word) => word.toUpperCase())}
            </p>
          </div>
          <div className="flex gap-2">
            {status === "ASSIGNED" && <button type="button" className="btn btn-line" disabled={action.pending} onClick={() => post("release")}>{t.release}</button>}
            {status !== "RESOLVED" && <button type="button" className="btn btn-line" disabled={action.pending} onClick={() => post("resolve")}>{t.resolve}</button>}
          </div>
        </header>
        <StaleNotice error={error} />
        <Thread messages={messages} composer={composer} className="flex-1 pb-6" />
        <div ref={composer} className="sticky bottom-0 z-10 -mx-2 bg-ground px-2 pt-2 pb-5 max-md:bottom-[calc(3.75rem+env(safe-area-inset-bottom))] max-md:pb-3">
          <ActionError error={action.error} />
          {status === "ASSIGNED"
            ? <Reply pending={action.pending} onSend={(body) => post("messages", { body })} />
            : <Handover conversation={conversation} pending={action.pending} onTake={() => post("takeover")} onReopen={() => post("reopen")} />}
        </div>
      </section>
      <aside className="pb-10 lg:sticky lg:top-24 lg:self-start">
        <h2 className="heading">{t.understood}</h2>
        <LeadFacts lead={lead} />
        <NextInLine current={conversation.id} conversations={inbox.conversations ?? []} now={now} />
      </aside>
    </div>
  );
}

function Handover({ conversation, pending, onTake, onReopen }: { conversation: ConversationSummary; pending: boolean; onTake: () => void; onReopen: () => void }) {
  const { t } = useI18n();
  const { status } = conversation;
  return (
    <div className="flex items-center justify-between gap-6 rounded-2xl bg-mint py-3 pr-3 pl-5">
      <p>{status === "RESOLVED" ? t.closed : status === "OPEN" ? t.aiAnswering : t.personNeeded}</p>
      {status === "RESOLVED"
        ? <button type="button" className="btn btn-line" disabled={pending} onClick={onReopen}>{t.reopen}</button>
        : <button type="button" className="btn btn-main" disabled={pending} onClick={onTake}>{t.take}</button>}
    </div>
  );
}

function Reply({ pending, onSend }: { pending: boolean; onSend: (body: string) => Promise<boolean> }) {
  const { t } = useI18n();
  const [body, setBody] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!body.trim() || pending) return;
    // The text stays in the field when sending fails, and so does a next one already half written.
    if (await onSend(body.trim())) setBody((current) => (current === body ? "" : current));
  }

  function onKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault();
      event.currentTarget.form?.requestSubmit();
    }
  }

  return (
    <form onSubmit={submit} className="flex items-end gap-3">
      <textarea
        className="input max-h-48 field-sizing-content resize-none !rounded-3xl !px-5 !py-3"
        rows={1}
        maxLength={4000}
        // On a phone, focusing would open the keyboard over the conversation being read.
        autoFocus={window.matchMedia("(hover: hover)").matches}
        placeholder={t.reply}
        aria-label={t.reply}
        title={t.replyHint}
        value={body}
        onChange={(event) => setBody(event.target.value)}
        onKeyDown={onKeyDown}
      />
      <button type="submit" className="btn btn-main !min-h-12" disabled={pending || !body.trim()}>{t.send}</button>
    </form>
  );
}

function NextInLine({ current, conversations, now }: { current: string; conversations: ConversationSummary[]; now: number }) {
  const { t, locale } = useI18n();
  const next = waitingLine(conversations).find((item) => item.id !== current);
  if (!next) return null;
  return (
    <Link href={`/conversas/${next.id}`} className="group mt-8 block">
      <span className="text-soft">{t.nextInLine}</span>
      <span className="mt-1 block text-xl leading-tight font-medium tracking-[-0.03em] group-hover:text-green">{next.lastCustomerMessage ?? t.noMessage}</span>
      <span className="mt-1 block text-soft">{customerLabel(next)}, {t.waitingFor(duration(now - Date.parse(next.waitingSince), locale))}</span>
    </Link>
  );
}
