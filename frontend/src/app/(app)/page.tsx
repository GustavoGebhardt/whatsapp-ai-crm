import type { Metadata } from "next";
import { Queue } from "@/screens/Queue";

export const metadata: Metadata = { title: "Fila" };

export default function Page() {
  return <Queue />;
}
