"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { useAuth } from "@/lib/auth";
import { useI18n } from "@/lib/i18n";

const links = [
  { href: "/", key: "dashboard" as const, icon: DashboardIcon },
  { href: "/conversas", key: "conversations" as const, icon: ChatIcon },
  { href: "/pipeline", key: "pipeline" as const, icon: PipelineIcon },
  { href: "/simulador", key: "simulator" as const, icon: PhoneIcon },
  { href: "/configuracoes", key: "settings" as const, icon: SettingsIcon },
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
    <div className="min-h-screen lg:grid lg:grid-cols-[248px_1fr]">
      <aside className="border-b border-line bg-ink text-cream lg:flex lg:min-h-screen lg:flex-col lg:border-b-0 lg:border-r lg:border-white/10">
        <div className="flex items-center justify-between px-5 py-5 lg:block">
          <div>
            <p className="serif text-3xl tracking-tight">{t.product}</p>
            <p className="mt-1 text-[11px] text-cream/45">{t.demoNote}</p>
          </div>
          <button type="button" onClick={toggle} className="text-xs text-cream/70 lg:mt-5">
            {t.language}
          </button>
        </div>
        <nav className="flex flex-wrap gap-1 px-3 pb-4 lg:flex-col lg:px-3">
          {links.map((link) => {
            const active = pathname === link.href || (link.href !== "/" && pathname.startsWith(link.href));
            const Icon = link.icon;
            return (
              <Link
                key={link.href}
                href={link.href}
                className={`flex items-center gap-2 rounded-xl px-3 py-2 text-sm whitespace-nowrap ${
                  active ? "bg-moss text-white" : "text-cream/75 hover:bg-white/5"
                }`}
              >
                <Icon />
                {t[link.key]}
              </Link>
            );
          })}
        </nav>
        <div className="mt-auto hidden px-5 pb-6 lg:block">
          <p className="text-sm">{user.displayName}</p>
          <p className="text-xs text-cream/60">{user.role === "ADMIN" ? t.adminRole : t.agentRole}</p>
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

function DashboardIcon() {
  return (
    <svg viewBox="0 0 20 20" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.6">
      <rect x="3" y="3" width="6" height="6" rx="1.2" />
      <rect x="11" y="3" width="6" height="6" rx="1.2" />
      <rect x="3" y="11" width="6" height="6" rx="1.2" />
      <rect x="11" y="11" width="6" height="6" rx="1.2" />
    </svg>
  );
}

function ChatIcon() {
  return (
    <svg viewBox="0 0 20 20" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.6">
      <path d="M4 5.5h12v7.2H8.2L4 16V5.5Z" />
    </svg>
  );
}

function PipelineIcon() {
  return (
    <svg viewBox="0 0 20 20" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.6">
      <path d="M4 5h12M4 10h8M4 15h10" />
    </svg>
  );
}

function PhoneIcon() {
  return (
    <svg viewBox="0 0 20 20" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.6">
      <rect x="6" y="2.8" width="8" height="14.4" rx="1.6" />
      <path d="M9 14.6h2" />
    </svg>
  );
}

function SettingsIcon() {
  return (
    <svg viewBox="0 0 20 20" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="1.6">
      <circle cx="10" cy="10" r="2.2" />
      <path d="M10 3.4v1.6M10 15v1.6M3.4 10h1.6M15 10h1.6M5.3 5.3l1.1 1.1M13.6 13.6l1.1 1.1M14.7 5.3l-1.1 1.1M6.4 13.6l-1.1 1.1" />
    </svg>
  );
}
