import clsx from "clsx";
import { StatusDot } from "@/components/ui/StatusDot";
import type { DotTone } from "@/components/ui/StatusDot";
import type { SimulationStatus } from "@/types/device";

const STATUS_CONFIG: Record<SimulationStatus, { label: string; tone: DotTone; className: string }> = {
  CREATED: { label: "Created", tone: "neutral", className: "bg-text-secondary/10 text-text-secondary" },
  RUNNING: { label: "Running", tone: "success", className: "bg-success/10 text-success" },
  PAUSED: { label: "Paused", tone: "warning", className: "bg-warning/10 text-warning" },
  STOPPED: { label: "Stopped", tone: "neutral", className: "bg-text-secondary/10 text-text-secondary" },
  FAILED: { label: "Failed", tone: "critical", className: "bg-critical/10 text-critical" },
};

export function SimulationStatusBadge({ status }: { status: SimulationStatus }) {
  const config = STATUS_CONFIG[status];
  return (
    <span className={clsx("inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium", config.className)}>
      <StatusDot tone={config.tone} pulse={status === "RUNNING"} />
      {config.label}
    </span>
  );
}
