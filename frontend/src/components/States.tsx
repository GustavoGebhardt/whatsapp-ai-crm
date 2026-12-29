"use client";

import { useI18n } from "@/lib/i18n";

export function LoadingState() {
  const { t } = useI18n();
  return (
    <div className="rounded-2xl border border-line bg-paper p-8 text-ink-soft" role="status">
      {t.loading}
    </div>
  );
}

export function ErrorState({ onRetry }: { onRetry?: () => void }) {
  const { t } = useI18n();
  return (
    <div className="rounded-2xl border border-line bg-paper p-8">
      <p className="text-danger">{t.error}</p>
      {onRetry ? (
        <button
          type="button"
          onClick={onRetry}
          className="mt-4 rounded-full bg-ink px-4 py-2 text-sm text-cream"
        >
          {t.retry}
        </button>
      ) : null}
    </div>
  );
}

export function EmptyState({ message }: { message: string }) {
  return (
    <div className="rounded-2xl border border-dashed border-line bg-paper p-10 text-center text-ink-soft">
      {message}
    </div>
  );
}
