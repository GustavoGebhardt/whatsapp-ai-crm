"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { useAuth } from "@/lib/auth";
import { useI18n } from "@/lib/i18n";

const links = [
  { href: "/", key: "dashboard" as const },
  { href: "/conversas", key: "conversations" as const },
  { href: "/pipeline", key: "pipeline" as const },
  { href: "/simulador", key: "simulator" as const },
  { href: "/configuracoes", key: "settings" as const },
];

export function AppShell({ children }: { children: ReactNode }) {
  const { user, loading, logout } = useAuth();
  const { t, toggle } = useI18n();
  const pathname = usePathname();
  const router = useRouter();

  useEffect(() => {
    if (!loading && !user) {
      router.replace("/login");
    }
  }, [loading, user, router]);

  if (loading || !user) {
    return (
      <div className="flex min-h-screen items-center justify-center text-ink-soft">
        {t.loading}
      </div>
    );
  }

  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[260px_1fr]">
      <aside className="border-b border-line bg-ink text-cream lg:min-h-screen lg:border-b-0 lg:border-r lg:border-white/10">
        <div className="flex items-center justify-between px-5 py-5 lg:block">
          <div>
            <p className="serif text-3xl tracking-tight">{t.product}</p>
            <p className="mt-1 text-xs uppercase tracking-[0.18em] text-gold">{t.demoNote}</p>
          </div>
          <button type="button" onClick={toggle} className="text-xs text-cream/70 lg:mt-6">
            {t.language}
          </button>
        </div>
        <nav className="flex flex-wrap gap-1 px-3 pb-4 lg:flex-col lg:px-3">
          {links.map((link) => {
            const active = pathname === link.href || (link.href !== "/" && pathname.startsWith(link.href));
            return (
              <Link
                key={link.href}
                href={link.href}
                className={`rounded-xl px-3 py-2 text-sm whitespace-nowrap ${
                  active ? "bg-moss text-white" : "text-cream/75 hover:bg-white/5"
                }`}
              >
                {t[link.key]}
              </Link>
            );
          })}
        </nav>
        <div className="hidden px-5 pb-6 lg:block">
          <p className="text-sm">{user.displayName}</p>
          <p className="text-xs text-cream/60">{user.role === "ADMIN" ? "Admin" : "Agente"}</p>
          <button
            type="button"
            onClick={() => {
              logout();
              router.replace("/login");
            }}
            className="mt-3 text-xs text-gold"
          >
            {t.logout}
          </button>
        </div>
      </aside>
      <main className="px-4 py-6 sm:px-8">{children}</main>
    </div>
  );
}
