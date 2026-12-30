import { AppShell } from "@/components/AppShell";
import { InboxProvider } from "@/lib/inbox";

export default function AppLayout({ children }: { children: React.ReactNode }) {
  return (
    <InboxProvider>
      <AppShell>{children}</AppShell>
    </InboxProvider>
  );
}
