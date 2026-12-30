"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import { NoData, StaleNotice } from "@/components/States";
import { customerLabel, formatWhen, phoneLabel, statusLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { useInbox } from "@/lib/inbox";
import type { ConversationStatus, ConversationSummary } from "@/lib/types";
import { duration, useNow } from "@/lib/waiting";

const STATUSES: ConversationStatus[] = ["WAITING_HUMAN", "ASSIGNED", "OPEN", "RESOLVED"];

export function Conversations() {
  const { t, locale } = useI18n();
  const { conversations, error, refresh } = useInbox();
  const requested = useSearchParams().get("quem");
  const selected = STATUSES.find((status) => status === requested) ?? null;
  const [term, setTerm] = useState("");

  if (!conversations) {
    return <div className="gutter"><NoData error={error} onRetry={refresh} /></div>;
  }
  const shown = conversations.filter((item) => (!selected || item.status === selected) && matches(item, term));

  return (
    <div className="gutter w-full pt-5 pb-16 md:pt-8">
      <h1 className="title">{t.conversations}</h1>
      <StaleNotice error={error} />
      <div className="mt-6 flex flex-wrap items-center justify-between gap-x-10 gap-y-4">
        <nav className="flex flex-wrap gap-x-5 md:gap-x-6" aria-label={t.filterBy}>
          {[null, ...STATUSES].map((status) => {
            const count = status ? conversations.filter((item) => item.status === status).length : conversations.length;
            const active = selected === status;
            return (
              <Link
                key={status ?? "ALL"}
                href={status ? `/conversas?quem=${status}` : "/conversas"}
                replace
                scroll={false}
                aria-current={active ? "true" : undefined}
                className={`flex min-h-11 shrink-0 items-center gap-1.5 border-b-2 ${active ? "border-green font-medium" : "border-transparent text-soft hover:text-ink"}`}
              >
                {status === "RESOLVED" ? t.closedOnes : status ? statusLabel(status, locale) : t.all} <span>{count}</span>
              </Link>
            );
          })}
        </nav>
        <input type="search" className="input md:max-w-88" placeholder={t.search} aria-label={t.search} value={term} onChange={(event) => setTerm(event.target.value)} />
      </div>
      {shown.length ? (
        <ul className="mt-5 border-b border-line">
          {shown.map((item) => <Row key={item.id} conversation={item} />)}
        </ul>
      ) : (
        <p className="mt-5 border-t border-line py-10 text-soft">
          {conversations.length ? t.emptyFilter : <>{t.emptyConversations} <Link href="/simulador" className="link text-ink">{t.tryIt}</Link></>}
        </p>
      )}
    </div>
  );
}

function Row({ conversation }: { conversation: ConversationSummary }) {
  const { t, locale } = useI18n();
  const now = useNow();
  const { id, status, waitingSince, unreadCount, assignedAgentName, lastMessageAt } = conversation;
  const waiting = status === "WAITING_HUMAN" && waitingSince;

  return (
    <li className="border-t border-line">
      <Link
        href={`/conversas/${id}`}
        className="grid gap-x-8 py-3.5 hover:bg-mint/50 max-md:grid-cols-[1fr_auto] md:min-h-14 md:grid-cols-[13rem_minmax(0,1fr)_15rem_4.5rem] md:items-center"
      >
        <span className="min-w-0 font-semibold wrap-anywhere">{customerLabel(conversation)}</span>
        <span className="line-clamp-1 text-soft max-md:order-3 max-md:col-span-2">
          {conversation.lastCustomerMessage ?? conversation.lastMessagePreview}
          {unreadCount > 0 && <span className="ml-2 font-medium text-green">{t.unread(unreadCount)}</span>}
        </span>
        <span className={`max-md:order-4 max-md:col-span-2 ${waiting ? "font-medium" : "text-soft"}`}>
          {waiting
            ? capitalize(t.waitingFor(duration(now - Date.parse(waitingSince), locale)))
            : status === "ASSIGNED" && assignedAgentName ? t.heldBy(assignedAgentName) : statusLabel(status, locale)}
        </span>
        <span className="text-right text-soft">{lastMessageAt && formatWhen(lastMessageAt, now, locale)}</span>
      </Link>
    </li>
  );
}

const plain = (text: string) => text.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
const capitalize = (text: string) => text[0].toUpperCase() + text.slice(1);

function matches(item: ConversationSummary, term: string) {
  const wanted = plain(term.trim());
  if (!wanted) return true;
  return plain([item.customerName, item.customerPhone, phoneLabel(item.customerPhone), item.lastMessagePreview, item.lastCustomerMessage].join(" ")).includes(wanted);
}
