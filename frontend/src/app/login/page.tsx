"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/lib/auth";
import { useI18n } from "@/lib/i18n";
import { ApiRequestError } from "@/lib/api";

export default function LoginPage() {
  const { login } = useAuth();
  const { t, toggle } = useI18n();
  const router = useRouter();
  const [email, setEmail] = useState("admin@atende.demo");
  const [password, setPassword] = useState("AtendeDemo!2026");
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setPending(true);
    setError(null);
    try {
      await login(email, password);
      router.replace("/");
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : t.error);
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <section className="relative hidden overflow-hidden bg-ink px-12 py-16 text-cream lg:flex lg:flex-col lg:justify-between">
        <div>
          <p className="text-xs uppercase tracking-[0.22em] text-gold">{t.demoNote}</p>
          <h1 className="serif mt-6 max-w-md text-6xl leading-none">{t.product}</h1>
          <p className="mt-6 max-w-sm text-lg text-cream/75">{t.tagline}</p>
        </div>
        <div className="rounded-3xl border border-white/10 bg-white/5 p-6">
          <p className="text-sm text-cream/70">Ateliê Lume · dados fictícios</p>
          <p className="mt-3 text-sm leading-6 text-cream/80">
            Uma mensagem chega, a IA qualifica intenção, orçamento e prazo, o lead entra no pipeline
            e um humano assume quando a conversa está pronta ou travada.
          </p>
        </div>
      </section>
      <section className="flex items-center justify-center px-6 py-12">
        <form onSubmit={onSubmit} className="w-full max-w-md rounded-3xl border border-line bg-paper p-8 shadow-sm">
          <div className="flex items-start justify-between">
            <div>
              <h2 className="serif text-3xl">{t.loginTitle}</h2>
              <p className="mt-2 text-sm text-ink-soft">{t.loginSubtitle}</p>
            </div>
            <button type="button" onClick={toggle} className="text-xs text-moss">
              {t.language}
            </button>
          </div>
          <label className="mt-8 block text-sm">
            {t.email}
            <input
              className="mt-2 w-full rounded-xl border border-line bg-cream px-3 py-2"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              type="email"
              required
            />
          </label>
          <label className="mt-4 block text-sm">
            {t.password}
            <input
              className="mt-2 w-full rounded-xl border border-line bg-cream px-3 py-2"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              type="password"
              required
            />
          </label>
          {error ? <p className="mt-4 text-sm text-danger">{error}</p> : null}
          <button
            type="submit"
            disabled={pending}
            className="mt-6 w-full rounded-full bg-moss py-3 text-white disabled:opacity-60"
          >
            {pending ? t.loggingIn : t.enter}
          </button>
          <div className="mt-6 rounded-2xl bg-sand px-4 py-3 text-xs leading-6 text-ink-soft">
            <p>{t.demoAdmin}</p>
            <p>{t.demoAgent}</p>
            <p>{t.demoPassword}</p>
          </div>
        </form>
      </section>
    </div>
  );
}
