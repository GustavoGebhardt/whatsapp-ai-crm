import type { Metadata } from "next";
import { Pipeline } from "@/screens/Pipeline";

export const metadata: Metadata = { title: "Funil" };

export default function Page() {
  return <Pipeline />;
}
