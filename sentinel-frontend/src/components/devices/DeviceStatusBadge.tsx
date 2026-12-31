import clsx from "clsx";
import { StatusDot } from "@/components/ui/StatusDot";
import type { DeviceStatus } from "@/types/device";
import type { DotTone } from "@/components/ui/StatusDot";

const STATUS_CONFIG: Record<DeviceStatus, { label: string; tone: DotTone; className: string }> = {
  PENDING: { label: "Pending", tone: "neutral", className: "bg-text-secondary/10 text-text-secondary" },
  ONLINE: { label: "Online", tone: "success", className: "bg-success/10 text-success" },
  OFFLINE: { label: "Offline", tone: "critical", className: "bg-critical/10 text-critical" },
  DISABLED: { label: "Disabled", tone: "neutral", className: "bg-text-secondary/10 text-text-secondary" },
  ARCHIVED: { label: "Archived", tone: "neutral", className: "bg-text-secondary/10 text-text-secondary" },
};

export function DeviceStatusBadge({ status }: { status: DeviceStatus }) {
  const config = STATUS_CONFIG[status];
  return (
    <span className={clsx("inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium", config.className)}>
      <StatusDot tone={config.tone} pulse={status === "ONLINE"} />
      {config.label}
    </span>
  );
}
