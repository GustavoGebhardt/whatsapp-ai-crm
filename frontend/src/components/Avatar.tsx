import { initials } from "@/lib/format";

const tones = ["#1f6b54", "#8a5a2b", "#3d5a80", "#9b3d3d", "#5c4d7a", "#2f6f8f"];

export function Avatar({ name, phone, size = "md" }: { name: string | null; phone: string; size?: "sm" | "md" }) {
  const label = initials(name, phone);
  const tone = tones[(label.charCodeAt(0) + label.charCodeAt(label.length - 1)) % tones.length];
  const box = size === "sm" ? "h-8 w-8 text-xs" : "h-10 w-10 text-sm";
  return (
    <span
      aria-hidden
      className={`inline-flex shrink-0 items-center justify-center rounded-full font-medium text-white ${box}`}
      style={{ background: tone }}
    >
      {label}
    </span>
  );
}
