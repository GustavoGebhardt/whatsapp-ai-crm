"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import { ActionError } from "@/components/States";
import { Voice } from "@/components/Voice";
import { useI18n } from "@/lib/i18n";
import { useSession } from "@/lib/session";
import { useAction } from "@/lib/useLive";

const PASSWORD = "AtendeDemo!2026";
const ACCOUNTS = [
  { email: "admin@atende.demo", role: "admin" },
  { email: "agente@atende.demo", role: "agent" },
] as const;
const VOLUMES = [76, 52, 34, 21];

export function Login() {
  const { user, login } = useSession();
  const { t, toggle } = useI18n();
  const router = useRouter();
  const { run, pending, error } = useAction();
  const [email, setEmail] = useState<string>(ACCOUNTS[0].email);
  const [password, setPassword] = useState(PASSWORD);

  useEffect(() => {
    if (user) router.replace("/");
  }, [user, router]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    await run(() => login(email, password));
  }

  return (
    <div className="grid min-h-dvh lg:grid-cols-[minmax(0,1.45fr)_minmax(26rem,1fr)]">
      <section className="gutter flex flex-col bg-mint py-8 lg:py-10">
        <div className="flex items-center justify-between">
          <p className="text-[1.1875rem] font-semibold tracking-[-0.035em]">Atende</p>
          <button type="button" className="link min-h-11 lg:hidden" onClick={toggle}>{t.language}</button>
        </div>
        <ul className="my-auto grid gap-3 py-8 lg:gap-5">
          {t.loginVoices.map((text, index) => (
            <li key={text} className={index > 1 ? "max-lg:hidden" : ""}><Voice text={text} loud={VOLUMES[index]} /></li>
          ))}
        </ul>
        <p className="max-w-[52ch] text-[1.0625rem]">{t.loginStory}</p>
      </section>
      <section className="gutter flex flex-col py-8 lg:py-10">
        <button type="button" className="link min-h-11 self-end text-soft max-lg:hidden" onClick={toggle}>{t.language}</button>
        <form onSubmit={submit} className="my-auto w-full max-w-sm">
          <h1 className="title">{t.loginTitle}</h1>
          <label className="mt-7 block">
            <span className="text-soft">{t.email}</span>
            <input className="input mt-1" type="email" autoComplete="username" required value={email} onChange={(event) => setEmail(event.target.value)} />
          </label>
          <label className="mt-4 block">
            <span className="text-soft">{t.password}</span>
            <input className="input mt-1" type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
          </label>
          <button type="submit" className="btn btn-main mt-6 !min-h-12 w-full" disabled={pending}>{pending ? t.entering : t.enter}</button>
          <div className="mt-3"><ActionError error={error} /></div>
          <div className="mt-6 border-t border-line pt-4">
            <p className="text-soft">{t.demoAccounts}</p>
            {ACCOUNTS.map((account) => (
              <button key={account.email} type="button" className="flex min-h-11 w-full items-center justify-between gap-4 hover:text-green" onClick={() => { setEmail(account.email); setPassword(PASSWORD); }}>
                <span>{account.email}</span>
                <span className="text-soft">{t[account.role]}</span>
              </button>
            ))}
          </div>
        </form>
        <p className="mt-8 max-w-[44ch] text-[0.9375rem] text-soft">{t.demoNote}</p>
      </section>
    </div>
  );
}
