import type { Metadata, Viewport } from "next";
import { Host_Grotesk } from "next/font/google";
import { SessionProvider } from "@/lib/session";
import "./globals.css";

const host = Host_Grotesk({ variable: "--font-host", subsets: ["latin"] });

export const metadata: Metadata = {
  title: { default: "Atende", template: "%s | Atende" },
  description: "Projeto pessoal de demonstração: atendimento no WhatsApp com qualificação por IA e CRM.",
};

export const viewport: Viewport = { themeColor: "#ffffff" };

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="pt-BR" className={host.variable}>
      <body>
        <SessionProvider>{children}</SessionProvider>
      </body>
    </html>
  );
}
