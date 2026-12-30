"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { NoData } from "@/components/States";
import { useI18n } from "@/lib/i18n";
import { useInbox } from "@/lib/inbox";
import { useSession } from "@/lib/session";
import { waitingLine } from "@/lib/waiting";

const screens = [
  { href: "/", key: "queue" },
  { href: "/conversas", key: "conversations" },
  { href: "/funil", key: "pipeline" },
  { href: "/simulador", key: "simulator" },
  { href: "/configuracoes", key: "settings" },
] as const;

export function AppShell({ children }: { children: ReactNode }) {
  const { user, ready, error, retry, logout } = useSession();
  const { conversations } = useInbox();
  const { t, toggle } = useI18n();
  const pathname = usePathname();
  const router = useRouter();

  useEffect(() => {
    if (ready && !user && !error) router.replace("/login");
  }, [ready, user, error, router]);

  if (error && !user) {
    return <main className="gutter"><NoData error={error} onRetry={retry} /></main>;
  }
  if (!ready || !user) {
    return <div className="grid min-h-dvh place-items-center text-soft" role="status">{t.loading}</div>;
  }

  const waiting = waitingLine(conversations ?? []).length;
  const links = screens.map((screen) => ({
    ...screen,
    active: screen.href === "/" ? pathname === "/" : pathname.startsWith(screen.href),
    // The queue says its own number. Everywhere else, the menu is what reminds you that people are waiting.
    count: screen.key === "queue" && pathname !== "/" ? waiting : 0,
  }));

  return (
    <div className="flex min-h-dvh flex-col max-md:pb-[calc(3.75rem+env(safe-area-inset-bottom))]">
      <header className="gutter sticky top-0 z-20 flex h-14 items-center gap-7 bg-ground md:h-17">
        <Link href="/" className="mr-3 text-[1.1875rem] font-semibold tracking-[-0.035em] lg:mr-5">Atende</Link>
        <nav className="hidden gap-7 md:flex" aria-label={t.menu}>
          {links.map(({ href, key, active, count }) => (
            <Link key={href} href={href} aria-current={active ? "page" : undefined} className={active ? "font-medium" : "text-soft hover:text-ink"}>
              {t[key]}
              {count > 0 && <span className="ml-1.5 font-medium text-green">{count}</span>}
            </Link>
          ))}
        </nav>
        <button type="button" popoverTarget="account" className="ml-auto flex min-h-11 items-center text-soft hover:text-ink" aria-label={`${t.account}: ${user.displayName}`}>
          {user.displayName}
        </button>
      </header>

      <div id="account" popover="auto" className="inset-auto top-14 right-[clamp(1.25rem,3.9vw,3.5rem)] m-0 w-64 rounded-xl border border-line bg-ground p-4 text-ink shadow-[0_12px_40px_-12px_rgb(13_33_24/0.28)] md:top-16">
        <p className="font-medium">{user.displayName}</p>
        <p className="text-soft">{user.role === "ADMIN" ? t.admin : t.agent}</p>
        <div className="mt-3 border-t border-line pt-1">
          <button type="button" className="block min-h-11 w-full text-left hover:text-green" onClick={toggle}>{t.language}</button>
          <button type="button" className="block min-h-11 w-full text-left hover:text-green" onClick={logout}>{t.logout}</button>
        </div>
      </div>

      <main className="flex flex-1 flex-col">{children}</main>

      <nav className="fixed inset-x-0 bottom-0 z-20 grid grid-cols-[1fr_1.35fr_1fr_1.3fr_1.1fr] border-t border-line bg-ground px-1 pb-[env(safe-area-inset-bottom)] text-[0.875rem] md:hidden" aria-label={t.menu}>
        {links.map(({ href, key, active, count }) => (
          <Link key={href} href={href} aria-current={active ? "page" : undefined} className={`flex min-h-15 items-center justify-center gap-1 ${active ? "font-semibold" : "text-soft"}`}>
            {t[key]}
            {count > 0 && <span className="font-semibold text-green">{count}</span>}
          </Link>
        ))}
      </nav>
    </div>
  );
}
