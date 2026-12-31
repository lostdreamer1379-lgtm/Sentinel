import clsx from "clsx";

export type DotTone = "success" | "warning" | "critical" | "neutral";

const TONE_CLASSES: Record<DotTone, string> = {
  success: "bg-success",
  warning: "bg-warning",
  critical: "bg-critical",
  neutral: "bg-text-secondary",
};

export function StatusDot({ tone, pulse = false }: { tone: DotTone; pulse?: boolean }) {
  return (
    <span className="relative inline-flex h-2 w-2">
      {pulse && (
        <span
          className={clsx("absolute inline-flex h-full w-full animate-ping rounded-full opacity-60", TONE_CLASSES[tone])}
        />
      )}
      <span className={clsx("relative inline-flex h-2 w-2 rounded-full", TONE_CLASSES[tone])} />
    </span>
  );
}
