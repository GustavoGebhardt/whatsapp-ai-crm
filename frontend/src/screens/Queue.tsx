"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { ActionError, NoData, StaleNotice } from "@/components/States";
import { Voice } from "@/components/Voice";
import { api } from "@/lib/api";
import { budgetLabel, customerLabel, formatNumber, formatWeekday, intentLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import { useInbox } from "@/lib/inbox";
import type { AgentSettings, ConversationSummary, Kpis, Lead } from "@/lib/types";
import { useAction, useLive } from "@/lib/useLive";
import { duration, loudness, useNow, waitingLine, type Waiting } from "@/lib/waiting";

const IN_STRIP = 4;

export function Queue() {
  const { t } = useI18n();
  const { conversations, error, refresh } = useInbox();
  const settings = useLive<AgentSettings>("/api/settings", 60_000);

  if (!conversations) {
    return <div className="gutter"><NoData error={error} onRetry={refresh} /></div>;
  }
  const line = waitingLine(conversations);

  return (
    <>
      {/* The queue and its foot fill the window; the numbers start right below the fold. */}
      <div className="flex flex-col md:min-h-[calc(100dvh-4.25rem)]">
        <div className="gutter flex items-baseline justify-between gap-8 pt-3 pb-3 text-[1.0625rem] text-soft md:pt-6 md:pb-4">
          <h1>
            <strong className="font-semibold text-ink max-md:block">{line.length ? t.peopleWaiting(line.length) : t.nobodyWaiting}</strong>{" "}
            {line.length ? t.queueRule : t.queueEmptyRule}
          </h1>
          <p className="shrink-0 max-md:hidden">{settings.data?.businessName}</p>
        </div>
        <div className="gutter"><StaleNotice error={error} /></div>
        {line.length ? (
          <Line people={line} />
        ) : (
          <p className="gutter py-10"><Link href="/simulador" className="btn btn-line">{t.tryIt}</Link></p>
        )}
        <Strip conversations={conversations} />
      </div>
      <Numbers />
    </>
  );
}

function Line({ people }: { people: Waiting[] }) {
  const { t, locale } = useI18n();
  const router = useRouter();
  const now = useNow();
  const { refresh } = useInbox();
  const { run, pending, error } = useAction();
  const waited = (person: Waiting) => now - Date.parse(person.waitingSince);
  const longest = waited(people[0]);

  async function take(person: Waiting) {
    if (await run(() => api(`/api/conversations/${person.id}/takeover`, { method: "POST" }))) {
      router.push(`/conversas/${person.id}`);
    }
    refresh();
  }

  return (
    <>
      <div className="gutter"><ActionError error={error} /></div>
      <ol className="gutter mb-8">
        {people.map((person, index) => (
          <li
            key={person.id}
            className="row-in relative grid items-center gap-x-10 gap-y-2 border-line py-4 not-first:border-t md:grid-cols-[minmax(0,1fr)_19rem] md:py-2.5"
          >
            <Link href={`/conversas/${person.id}`} className="min-w-0 rounded-md hover:text-green">
              <Voice text={person.lastCustomerMessage ?? t.noMessage} loud={loudness(waited(person), longest)} />
            </Link>
            <div className="flex items-center justify-between gap-5">
              <p className="min-w-0 leading-snug wrap-anywhere">
                <span className="block font-semibold">{customerLabel(person)}</span>
                <span className="text-soft">{t.waitingFor(duration(waited(person), locale))}</span>
              </p>
              <button
                type="button"
                className={`btn ${index === 0 ? "btn-main" : "btn-line"}`}
                disabled={pending}
                aria-label={t.takeFrom(customerLabel(person))}
                onClick={() => take(person)}
              >
                {t.take}
              </button>
            </div>
          </li>
        ))}
      </ol>
    </>
  );
}

/** Who is being looked after already. It stays at the foot of the window, so the queue is never read alone. */
function Strip({ conversations }: { conversations: ConversationSummary[] }) {
  const { t, locale } = useI18n();
  const leads = useLive<Lead[]>("/api/leads", 15_000).data;
  const withAi = conversations.filter((item) => item.status === "OPEN");
  const withTeam = conversations.filter((item) => item.status === "ASSIGNED");

  function detail(conversation: ConversationSummary) {
    const lead = leads?.find((item) => item.conversationId === conversation.id);
    return lead ? (budgetLabel(lead.budget, locale) ?? intentLabel(lead.intent, locale)?.toLocaleLowerCase(locale)) : null;
  }

  return (
    <section className="gutter z-10 mt-auto flex flex-wrap gap-x-10 gap-y-2 bg-mint py-4 text-[#35493f] md:sticky md:bottom-0 md:flex-nowrap md:overflow-hidden">
      <h2 className="shrink-0 font-semibold text-ink max-md:w-full">
        <Link href="/conversas?quem=OPEN" className="link decoration-transparent">{t.aiHandling(withAi.length)}</Link>
      </h2>
      {withAi.slice(0, IN_STRIP).map((item) => (
        <Link key={item.id} href={`/conversas/${item.id}`} className="link min-w-0 max-w-full truncate md:max-w-60 decoration-transparent md:max-xl:hidden">
          {[customerLabel(item), detail(item)].filter(Boolean).join(", ")}
        </Link>
      ))}
      {withAi.length > IN_STRIP && <Link href="/conversas?quem=OPEN" className="link shrink-0 decoration-transparent md:max-xl:hidden">{t.andMore(withAi.length - IN_STRIP)}</Link>}
      {withTeam.length > 0 && (
        <Link href="/conversas?quem=ASSIGNED" className="link ml-auto shrink-0 font-semibold text-ink decoration-transparent max-md:mt-2 max-md:w-full">{t.teamHandling(withTeam.length)}</Link>
      )}
    </section>
  );
}

function Numbers() {
  const { t, locale } = useI18n();
  const { data } = useLive<Kpis>("/api/dashboard/kpis", 30_000);
  if (!data) return null;

  const figures = [
    [formatNumber(data.conversations, locale), t.kpiConversations],
    [formatNumber(data.inboundMessages, locale), t.kpiInbound],
    [`${formatNumber(data.handoffRatePercent, locale)}%`, t.kpiHandoff],
    [t.seconds(formatNumber(data.averageResponseMs / 1000, locale, 1)), t.kpiResponse],
    [formatNumber(data.qualifiedLeads, locale), t.kpiQualified],
  ];
  const busiest = Math.max(1, ...data.volumeByDay.map((day) => day.conversations));

  return (
    <section className="gutter grid gap-x-20 gap-y-10 py-12 lg:grid-cols-[1.4fr_1fr]">
      <div>
        <h2 className="heading">{t.numbers}</h2>
        <dl className="mt-4">
          {figures.map(([value, label]) => (
            <div key={label} className="flex flex-row-reverse items-baseline justify-end gap-4 border-t border-line py-2.5">
              <dt className="text-soft">{label}</dt>
              <dd className="w-24 shrink-0 text-2xl font-medium tracking-[-0.035em]">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
      <div>
        <h2 className="heading">{t.lastWeek}</h2>
        <ul className="mt-4">
          {data.volumeByDay.map(({ day, conversations }) => (
            <li key={day} className="grid grid-cols-[3.5rem_1fr_2rem] items-center border-t border-line py-2">
              <span className="text-soft">{formatWeekday(day, locale)}</span>
              <span className="h-1.5 rounded-full bg-green" style={{ width: `${(conversations / busiest) * 100}%` }} />
              <span className="text-right font-medium" aria-label={t.conversationCount(conversations)}>{conversations}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
