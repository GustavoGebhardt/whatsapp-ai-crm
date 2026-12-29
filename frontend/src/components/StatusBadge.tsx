import { statusLabel } from "@/lib/format";
import type { Locale } from "@/lib/i18n";
import type { ConversationStatus } from "@/lib/types";

const styles: Record<ConversationStatus, string> = {
  OPEN: "bg-[#e7f3ee] text-[#1f6b54]",
  WAITING_HUMAN: "bg-[#f8eadf] text-[#9a4d2e]",
  ASSIGNED: "bg-[#e7eef8] text-[#2f4f7a]",
  RESOLVED: "bg-[#eeeae3] text-[#5c564c]",
};

export function StatusBadge({ status, locale }: { status: ConversationStatus; locale: Locale }) {
  return (
    <span className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${styles[status]}`}>
      {statusLabel(status, locale)}
    </span>
  );
}
