"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { AppShell } from "@/components/AppShell";
import { ErrorState, LoadingState } from "@/components/States";
import { api } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { useI18n } from "@/lib/i18n";
import type { AgentSettings, IntegrationStatus } from "@/lib/types";

export default function SettingsPage() {
  const { t } = useI18n();
  const { user } = useAuth();
  const [settings, setSettings] = useState<AgentSettings | null>(null);
  const [integrations, setIntegrations] = useState<IntegrationStatus | null>(null);
  const [error, setError] = useState(false);
  const [saved, setSaved] = useState(false);
  const isAdmin = user?.role === "ADMIN";

  const load = useCallback(() => {
    setError(false);
    Promise.all([api<AgentSettings>("/api/settings"), api<IntegrationStatus>("/api/integrations")])
      .then(([nextSettings, nextIntegrations]) => {
        setSettings(nextSettings);
        setIntegrations(nextIntegrations);
      })
      .catch(() => setError(true));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!settings || !isAdmin) {
      return;
    }
    await api("/api/settings", {
      method: "PUT",
      body: JSON.stringify(settings),
    });
    setSaved(true);
    load();
  }

  return (
    <AppShell>
      <h1 className="serif text-4xl">{t.settings}</h1>
      <div className="mt-6 max-w-2xl">
        {error ? <ErrorState onRetry={load} /> : null}
        {!error && !settings ? <LoadingState /> : null}
        {integrations ? (
          <div className="mb-6 rounded-2xl border border-line bg-paper p-5 text-sm">
            <p className="font-medium">{t.integrations}</p>
            <p className="mt-2 text-ink-soft">
              {t.channel}: {labelIntegration(integrations.channel, t)} · {t.ai}: {labelIntegration(integrations.ai, t)} · {t.crm}: {labelIntegration(integrations.crm, t)}
            </p>
          </div>
        ) : null}
        {settings ? (
          <form onSubmit={onSubmit} className="space-y-4 rounded-3xl border border-line bg-paper p-6">
            {!isAdmin ? <p className="text-sm text-ink-soft">{t.adminOnly}</p> : null}
            <Field
              label={t.businessName}
              value={settings.businessName}
              disabled={!isAdmin}
              onChange={(value) => setSettings({ ...settings, businessName: value })}
            />
            <label className="block text-sm">
              {t.greeting}
              <textarea
                className="mt-2 min-h-28 w-full rounded-xl border border-line bg-cream px-3 py-2"
                value={settings.greeting}
                disabled={!isAdmin}
                onChange={(e) => setSettings({ ...settings, greeting: e.target.value })}
              />
            </label>
            <Field
              label={t.threshold}
              type="number"
              value={String(settings.qualificationThreshold)}
              disabled={!isAdmin}
              onChange={(value) => setSettings({ ...settings, qualificationThreshold: Number(value) })}
            />
            <Field
              label={t.maxTurns}
              type="number"
              value={String(settings.maxAiTurns)}
              disabled={!isAdmin}
              onChange={(value) => setSettings({ ...settings, maxAiTurns: Number(value) })}
            />
            <Field
              label={t.timeout}
              type="number"
              value={String(settings.aiTimeoutMs)}
              disabled={!isAdmin}
              onChange={(value) => setSettings({ ...settings, aiTimeoutMs: Number(value) })}
            />
            <Field
              label={t.retries}
              type="number"
              value={String(settings.aiMaxRetries)}
              disabled={!isAdmin}
              onChange={(value) => setSettings({ ...settings, aiMaxRetries: Number(value) })}
            />
            <label className="flex items-center gap-2 text-sm">
              <input
                type="checkbox"
                checked={settings.handoffOnAiFailure}
                disabled={!isAdmin}
                onChange={(e) => setSettings({ ...settings, handoffOnAiFailure: e.target.checked })}
              />
              {t.handoffOnFailure}
            </label>
            {isAdmin ? (
              <button type="submit" className="rounded-full bg-moss px-5 py-2 text-white">
                {t.save}
              </button>
            ) : null}
            {saved ? <p className="text-sm text-moss">{t.saved}</p> : null}
          </form>
        ) : null}
      </div>
    </AppShell>
  );
}

function labelIntegration(value: string, t: ReturnType<typeof useI18n>["t"]) {
  const labels: Record<string, string> = {
    simulator: t.integrationSimulator,
    "whatsapp-cloud": t.integrationWhatsapp,
    demo: t.integrationDemoAgent,
    "openai-compatible": t.integrationOpenAi,
    simulated: t.integrationSimulatedCrm,
    chatwoot: t.integrationChatwoot,
  };
  return labels[value] ?? value;
}

function Field({
  label,
  value,
  onChange,
  disabled,
  type = "text",
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  disabled: boolean;
  type?: string;
}) {
  return (
    <label className="block text-sm">
      {label}
      <input
        type={type}
        className="mt-2 w-full rounded-xl border border-line bg-cream px-3 py-2"
        value={value}
        disabled={disabled}
        onChange={(e) => onChange(e.target.value)}
      />
    </label>
  );
}
