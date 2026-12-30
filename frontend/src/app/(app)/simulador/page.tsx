import type { Metadata } from "next";
import { Simulator } from "@/screens/Simulator";

export const metadata: Metadata = { title: "Simulador" };

export default function Page() {
  return <Simulator />;
}
