import { formatDay, stageLabel } from "@/lib/format";
import type { Locale } from "@/lib/i18n";
import type { LeadStage } from "@/lib/types";

const stages: LeadStage[] = ["NEW", "QUALIFYING", "QUALIFIED", "HANDOFF", "WON", "LOST"];

export function VolumeChart({
  points,
  locale,
  title,
}: {
  points: Array<{ day: string; conversations: number }>;
  locale: Locale;
  title: string;
}) {
  const max = Math.max(1, ...points.map((point) => point.conversations));
  return (
    <section className="flex h-full flex-col rounded-2xl border border-line bg-paper p-5">
      <h2 className="text-sm font-medium text-ink-soft">{title}</h2>
      <div className="mt-4 grid h-44 grid-cols-7 items-end gap-2 sm:gap-3">
        {points.map((point) => (
          <div key={point.day} className="flex h-full min-w-0 flex-col items-center">
            <span className="text-xs text-ink-soft">{point.conversations}</span>
            <div className="mt-2 flex w-full flex-1 items-end rounded-lg bg-sand/70 px-1">
              <div
                className="w-full rounded-md bg-moss"
                style={{ height: `${Math.max(10, (point.conversations / max) * 100)}%` }}
              />
            </div>
            <span className="mt-2 h-8 text-center text-[10px] leading-4 text-ink-soft sm:text-[11px]">
              {formatDay(point.day, locale)}
            </span>
          </div>
        ))}
      </div>
    </section>
  );
}

export function StageChart({
  pipeline,
  locale,
  title,
}: {
  pipeline: Record<string, number>;
  locale: Locale;
  title: string;
}) {
  const total = Math.max(1, stages.reduce((sum, stage) => sum + (pipeline[stage] ?? 0), 0));
  return (
    <section className="rounded-2xl border border-line bg-paper p-5">
      <h2 className="text-sm font-medium text-ink-soft">{title}</h2>
      <div className="mt-5 space-y-3">
        {stages.map((stage) => {
          const count = pipeline[stage] ?? 0;
          return (
            <div key={stage}>
              <div className="mb-1 flex items-center justify-between text-sm">
                <span>{stageLabel(stage, locale)}</span>
                <span className="text-ink-soft">{count}</span>
              </div>
              <div className="h-2 overflow-hidden rounded-full bg-sand">
                <div className="h-full rounded-full bg-moss" style={{ width: `${(count / total) * 100}%` }} />
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
}
