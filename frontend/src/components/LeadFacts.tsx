"use client";

import { budgetLabel, intentLabel, sourceLabel, stageLabel, timelineLabel } from "@/lib/format";
import { useI18n } from "@/lib/i18n";
import type { Lead } from "@/lib/types";

/** The record the AI fills in while it talks. */
export function LeadFacts({ lead }: { lead: Lead | null }) {
  const { t, locale } = useI18n();
  if (!lead) return <p className="mt-2 max-w-[34ch] text-soft">{t.notUnderstood}</p>;

  const facts = [
    { label: t.intent, value: intentLabel(lead.intent, locale) },
    { label: t.budget, value: budgetLabel(lead.budget, locale) },
    { label: t.timeline, value: timelineLabel(lead.timeline, locale) },
    { label: t.score, value: lead.score === null ? null : t.scoreOf(lead.score) },
    { label: t.stage, value: stageLabel(lead.stage, locale) },
    { label: t.source, value: sourceLabel(lead.qualificationSource, locale) },
  ];

  return (
    <>
      {lead.summary && <p className="mt-2 max-w-[44ch]">{lead.summary}</p>}
      <dl className="mt-4">
        {facts.map(({ label, value }) => (
          <div key={label} className="grid grid-cols-[7rem_1fr] border-t border-line py-2.5">
            <dt className="text-soft">{label}</dt>
            <dd className={value ? "font-medium" : "text-soft"}>{value ?? t.unknown}</dd>
          </div>
        ))}
      </dl>
    </>
  );
}
