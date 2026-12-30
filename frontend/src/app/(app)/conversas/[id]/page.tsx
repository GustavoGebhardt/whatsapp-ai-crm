import type { Metadata } from "next";
import { Conversation } from "@/screens/Conversation";

export const metadata: Metadata = { title: "Conversa" };

export default function Page() {
  return <Conversation />;
}
