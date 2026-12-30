import { expect, test } from "@playwright/test";

test("a customer talks to the AI, joins the queue and is answered by a person", async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@atende.demo");
  await page.getByLabel("Senha").fill("AtendeDemo!2026");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  await expect(page.getByRole("heading", { level: 1, name: /espera/ })).toBeVisible();

  const menu = page.getByRole("navigation", { name: "Menu principal" });
  await menu.getByRole("link", { name: "Simulador" }).click();
  await expect(page.getByRole("heading", { name: "Escreva como cliente." })).toBeVisible();

  const stamp = Date.now().toString().slice(-6);
  const customer = `Visitante E2E ${stamp}`;
  await page.getByLabel("Nome do cliente").fill(customer);
  await page.getByLabel("Telefone").fill(`+5511999${stamp}`);

  const box = page.getByPlaceholder("Digite uma mensagem…");
  const send = page.getByRole("button", { name: "Enviar" });
  await box.fill("Quero um orçamento para a sala");
  await send.click();
  await expect(page.getByText("investimento")).toBeVisible({ timeout: 15_000 });

  await box.fill("Meu orçamento é até R$ 9 mil");
  await send.click();
  await expect(page.getByText("prazo ideal")).toBeVisible({ timeout: 15_000 });

  await box.fill("Preciso resolver ainda este mês");
  await send.click();
  await expect(page.getByText("Está na fila, esperando uma pessoa.")).toBeVisible({ timeout: 15_000 });
  await expect(page.getByRole("definition").filter({ hasText: /^Orçamento$/ })).toBeVisible();

  await menu.getByRole("link", { name: /^Fila/ }).click();
  await expect(page.getByRole("link", { name: "Preciso resolver ainda este mês", exact: true }).first()).toBeVisible();
  await page.getByRole("button", { name: `Assumir a conversa com ${customer}` }).click();

  await expect(page.getByRole("heading", { level: 1, name: customer })).toBeVisible();
  const reply = page.getByPlaceholder("Escreva sua resposta");
  await reply.fill("Oi! Separei três opções para a sua sala.");
  await reply.press("Enter");
  await expect(page.getByRole("listitem").getByText("Separei três opções")).toBeVisible();
  await expect(reply).toHaveValue("");

  await page.getByRole("button", { name: "Encerrar" }).click();
  await expect(page.getByText("Conversa encerrada.")).toBeVisible();
  await page.getByRole("button", { name: "Reabrir" }).click();
  await expect(reply).toBeVisible();
  await page.getByRole("button", { name: "Encerrar" }).click();
  await expect(page.getByText("Conversa encerrada.")).toBeVisible();

  await menu.getByRole("link", { name: "Conversas" }).click();
  await page.getByRole("link", { name: /^Encerradas/ }).click();
  await page.getByRole("searchbox").fill(customer);
  await expect(page.getByRole("link", { name: new RegExp(customer) })).toBeVisible();
});

test("a lead changes stage and the settings are saved", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
  const menu = page.getByRole("navigation", { name: "Menu principal" });
  await menu.getByRole("link", { name: "Funil" }).click();

  await page.getByRole("button", { name: /Clara Dias/ }).click();
  const stage = page.getByLabel("Mover para");
  const before = await stage.inputValue();
  const target = before === "WON" ? "QUALIFIED" : "WON";
  for (const next of [target, before]) {
    const saved = page.waitForResponse((response) => response.url().includes("/stage") && response.ok());
    await stage.selectOption(next);
    await saved;
    await expect(stage).toHaveValue(next);
  }

  await menu.getByRole("link", { name: "Ajustes" }).click();
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.getByText("Ajustes salvos.")).toBeVisible();
});
