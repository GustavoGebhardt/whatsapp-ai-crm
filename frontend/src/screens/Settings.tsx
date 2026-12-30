"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import { ActionError, NoData } from "@/components/States";
import { api } from "@/lib/api";
import { useI18n } from "@/lib/i18n";
import { useSession } from "@/lib/session";
import type { AgentSettings, IntegrationStatus } from "@/lib/types";
import { useAction, useLive } from "@/lib/useLive";

const SLOW = 60_000;

export function Settings() {
  const { t } = useI18n();
  const settings = useLive<AgentSettings>("/api/settings", SLOW);
  const integrations = useLive<IntegrationStatus>("/api/integrations", SLOW).data;

  if (!settings.data) {
    return <div className="gutter"><NoData error={settings.error} onRetry={settings.refresh} /></div>;
  }
  return (
    <div className="gutter grid w-full gap-x-20 gap-y-12 pt-5 pb-16 md:pt-8 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <div>
        <h1 className="title">{t.settingsTitle}</h1>
        <SettingsForm initial={settings.data} />
      </div>
      {integrations && (
        <aside className="lg:pt-24">
          <h2 className="heading">{t.integrations}</h2>
          <dl className="mt-3">
            {([[t.channel, integrations.channel], [t.ai, integrations.ai], [t.crm, integrations.crm]] as const).map(([label, value]) => (
              <div key={label} className="grid grid-cols-[5rem_1fr] border-t border-line py-2.5">
                <dt className="text-soft">{label}</dt>
                <dd className="font-medium">{t.integrationNames[value] ?? value}</dd>
              </div>
            ))}
          </dl>
        </aside>
      )}
    </div>
  );
}

/** Uncontrolled on purpose: a background refresh never replaces what someone is typing. */
function SettingsForm({ initial }: { initial: AgentSettings }) {
  const { t } = useI18n();
  const isAdmin = useSession().user?.role === "ADMIN";
  const { run, pending, error } = useAction();
  const [saved, setSaved] = useState(false);

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const next = {
      businessName: String(form.get("businessName")),
      greeting: String(form.get("greeting")),
      qualificationThreshold: Number(form.get("threshold")),
      maxAiTurns: Number(form.get("maxTurns")),
      aiTimeoutMs: Math.round(Number(form.get("timeout")) * 1000),
      aiMaxRetries: Number(form.get("retries")),
      handoffOnAiFailure: form.get("handoffOnFailure") === "on",
    };
    setSaved(false);
    setSaved(await run(() => api("/api/settings", { method: "PUT", body: JSON.stringify(next) })));
  }

  return (
    <form onSubmit={save} onChange={() => setSaved(false)} className="mt-6">
      {!isAdmin && <p className="mb-6 text-soft">{t.adminOnly}</p>}
      <fieldset disabled={!isAdmin || pending} className="border-b border-line">
        <Field name="businessName" label={t.businessName} help={t.businessNameHelp}>
          <input id="businessName" name="businessName" className="input" required maxLength={120} defaultValue={initial.businessName} />
        </Field>
        <Field name="greeting" label={t.greeting} help={t.greetingHelp}>
          <textarea id="greeting" name="greeting" className="input min-h-28 field-sizing-content" required maxLength={1000} defaultValue={initial.greeting} />
        </Field>
        <NumberField name="threshold" label={t.threshold} help={t.thresholdHelp} min={0} max={100} value={initial.qualificationThreshold} />
        <NumberField name="maxTurns" label={t.maxTurns} help={t.maxTurnsHelp} min={1} max={20} value={initial.maxAiTurns} />
        <NumberField name="timeout" label={t.timeout} help={t.timeoutHelp} min={0.5} max={30} step={0.5} value={initial.aiTimeoutMs / 1000} />
        <NumberField name="retries" label={t.retries} help={t.retriesHelp} min={0} max={5} value={initial.aiMaxRetries} />
        <Field name="handoffOnFailure" label={t.handoffOnFailure} help={t.handoffOnFailureHelp}>
          <input id="handoffOnFailure" name="handoffOnFailure" type="checkbox" className="size-6 accent-green" defaultChecked={initial.handoffOnAiFailure} />
        </Field>
      </fieldset>
      {isAdmin && (
        <div className="mt-6 flex items-center gap-5">
          <button type="submit" className="btn btn-main" disabled={pending}>{t.save}</button>
          <ActionError error={error} />
          {saved && <p role="status">{t.saved}</p>}
        </div>
      )}
    </form>
  );
}

function Field({ name, label, help, children }: { name: string; label: string; help: string; children: ReactNode }) {
  return (
    <div className="grid items-center gap-x-12 gap-y-2.5 border-t border-line py-4 md:grid-cols-[19rem_minmax(0,1fr)]">
      <div>
        <label htmlFor={name} className="font-medium">{label}</label>
        <p id={`${name}-help`} className="text-[0.9375rem] text-soft">{help}</p>
      </div>
      <div>{children}</div>
    </div>
  );
}

function NumberField({ name, label, help, value, min, max, step = 1 }: { name: string; label: string; help: string; value: number; min: number; max: number; step?: number }) {
  return (
    <Field name={name} label={label} help={help}>
      <input id={name} name={name} type="number" inputMode="decimal" className="input !w-28" required min={min} max={max} step={step} defaultValue={value} aria-describedby={`${name}-help`} />
    </Field>
  );
}
