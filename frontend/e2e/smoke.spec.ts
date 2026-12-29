import { expect, test } from "@playwright/test";

test("login, qualify a lead in the simulator, and see it on the dashboard", async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("E-mail").fill("admin@atende.demo");
  await page.getByLabel("Senha").fill("AtendeDemo!2026");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByRole("heading", { name: "Painel" })).toBeVisible();

  await page.getByRole("navigation").getByRole("link", { name: "Simulador" }).click();
  await expect(page.getByRole("heading", { name: "Simulador" })).toBeVisible();

  const stamp = Date.now().toString().slice(-6);
  const phone = `+5511999${stamp}`;
  const customer = `Visitante E2E ${stamp}`;
  await page.getByLabel("Nome do cliente").fill(customer);
  await page.getByLabel("Telefone").fill(phone);

  const box = page.getByPlaceholder("Digite uma mensagem…");
  await box.fill("Quero um orçamento para a sala");
  await page.getByRole("button", { name: "Enviar" }).click();
  await expect(page.getByText("investimento")).toBeVisible({ timeout: 15000 });

  await box.fill("Meu orçamento é até R$ 9 mil");
  await page.getByRole("button", { name: "Enviar" }).click();
  await expect(page.getByText("prazo ideal")).toBeVisible({ timeout: 15000 });

  await box.fill("Preciso resolver ainda este mês");
  await page.getByRole("button", { name: "Enviar" }).click();
  await expect(page.getByText("especialista")).toBeVisible({ timeout: 15000 });

  await page.getByRole("link", { name: "Conversas" }).click();
  await expect(page.getByText(customer)).toBeVisible({ timeout: 15000 });
  await page.getByText(customer).click();
  await expect(page.getByText("Qualificação da IA")).toBeVisible();
  await expect(page.getByRole("definition").filter({ hasText: /^Orçamento$/ })).toBeVisible();
});
