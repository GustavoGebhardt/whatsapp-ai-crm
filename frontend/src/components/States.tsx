"use client";

import { useI18n } from "@/lib/i18n";

/** What a screen shows while it has no data: waiting for the first answer, or why there is none. */
export function NoData({ error, onRetry }: { error: string | null; onRetry: () => void }) {
  const { t } = useI18n();
  if (!error) return <p className="py-10 text-soft" role="status">{t.loading}</p>;
  return (
    <div className="py-10" role="alert">
      <p className="heading">{error}</p>
      <button type="button" className="btn btn-line mt-4" onClick={onRetry}>{t.retry}</button>
    </div>
  );
}

/** Data is on screen, but the last refresh failed. */
export function StaleNotice({ error }: { error: string | null }) {
  const { t } = useI18n();
  return error ? <p className="py-2 text-danger" role="status">{t.staleData}</p> : null;
}

export function ActionError({ error }: { error: string | null }) {
  return error ? <p className="text-danger" role="alert">{error}</p> : null;
}
