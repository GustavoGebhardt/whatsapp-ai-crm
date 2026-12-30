import type { CSSProperties } from "react";

/** A customer's own words, as loud as they have been waiting. See `loudness` for the size. */
export function Voice({ text, loud, className = "" }: { text: string; loud: number; className?: string }) {
  return (
    <span className="@container block min-w-0">
      <span className={`voice ${className}`} style={{ "--loud": loud, "--length": Math.max(12, text.length) } as CSSProperties}>
        {text}
      </span>
    </span>
  );
}
