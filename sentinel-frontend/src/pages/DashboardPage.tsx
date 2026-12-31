import { Wifi, AlertTriangle, Activity, Gauge, Server } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { DeviceStatusBadge } from "@/components/devices/DeviceStatusBadge";
import { usePlatformStatus } from "@/hooks/usePlatformStatus";
import { useFleetSummary } from "@/hooks/useHealth";
import { useDevices } from "@/hooks/useDevices";

/**
 * Fleet dashboard. Every summary card and the device status list below are
 * now backed by GET /api/v1/fleet/summary and GET /api/v1/devices - real,
 * live backend data computed from actual device/telemetry state, per the
 * Phase 4 completion criteria ("the dashboard reflects actual backend
 * activity and updates when simulations run"). Charted telemetry trends
 * and an anomaly-driven alert count remain honest empty states: the former
 * needs aggregated multi-sensor time-series rendering this phase didn't
 * build yet, and the latter needs Phase 5's anomaly detection, which does
 * not exist.
 */
export function DashboardPage() {
  const { data: status } = usePlatformStatus();
  const { data: fleetSummary, isLoading: summaryLoading } = useFleetSummary();
  const { data: devices, isLoading: devicesLoading } = useDevices();

  return (
    <AppShell title="Dashboard" subtitle="Real-time overview of your IoT device fleet and sensor data">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <SummaryCard
          icon={Wifi}
          label="Online Devices"
          value={summaryLoading ? "—" : String(fleetSummary?.onlineCount ?? 0)}
          hint={fleetSummary ? `${fleetSummary.totalActiveDevices} total active` : "Loading..."}
        />
        <SummaryCard
          icon={Server}
          label="Offline"
          value={summaryLoading ? "—" : String(fleetSummary?.offlineCount ?? 0)}
          hint="Devices that missed their heartbeat window"
        />
        <SummaryCard
          icon={AlertTriangle}
          label="Active Alerts"
          value="—"
          hint="Anomaly detection arrives in Phase 5"
        />
        <SummaryCard
          icon={Gauge}
          label="Avg Health"
          value={summaryLoading ? "—" : `${fleetSummary?.averageHealthScore ?? 0}%`}
          hint="Connectivity + telemetry freshness + sensor status + battery"
        />
      </div>

      <div className="mt-4 grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader title="Telemetry" subtitle="Live sensor readings across the fleet" />
          <EmptyState
            icon={Activity}
            title="Charted trends arrive in Phase 4+"
            description="Start a simulation from the Simulator page, then view live readings on the Telemetry page. Multi-sensor charted trends on this dashboard are a planned refinement."
          />
        </Card>

        <Card>
          <CardHeader title="Platform Status" subtitle="Live connection to the Sentinel backend" />
          {status ? (
            <dl className="grid grid-cols-2 gap-4 text-sm">
              <StatusField label="Product" value={status.product} />
              <StatusField label="Version" value={status.version} />
              <StatusField label="Phase" value={status.phase} />
              <StatusField label="Server time" value={new Date(status.serverTime).toLocaleString()} />
            </dl>
          ) : (
            <EmptyState
              icon={Server}
              title="Backend not reachable"
              description="Start the backend with the Maven Wrapper and PostgreSQL via Docker Compose, then refresh this page. See LOCAL_SETUP_GUIDE.md."
            />
          )}
        </Card>
      </div>

      <div className="mt-4">
        <Card>
          <CardHeader title="Device Status" subtitle="Live fleet status" />
          {devicesLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading...</p>}
          {devices && devices.length === 0 && (
            <EmptyState
              icon={Server}
              title="No devices registered"
              description="Register a device on the Devices page to see it here."
            />
          )}
          {devices && devices.length > 0 && (
            <div className="divide-y divide-border">
              {devices.slice(0, 8).map((device) => (
                <div key={device.id} className="flex items-center justify-between py-3">
                  <div>
                    <p className="text-sm font-medium text-text-primary">{device.name}</p>
                    <p className="text-xs text-text-secondary">{device.location || "No location set"}</p>
                  </div>
                  <DeviceStatusBadge status={device.status} />
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
    </AppShell>
  );
}

function SummaryCard({
  icon: Icon,
  label,
  value,
  hint,
}: {
  icon: typeof Wifi;
  label: string;
  value: string;
  hint: string;
}) {
  return (
    <Card>
      <div className="flex items-start justify-between">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-wide text-text-secondary">{label}</p>
          <p className="mt-2 text-3xl font-semibold tabular-nums text-text-primary">{value}</p>
        </div>
        <div className="rounded-lg bg-bg-elevated p-2 text-text-secondary">
          <Icon size={18} />
        </div>
      </div>
      <p className="mt-3 text-[11px] text-text-secondary/80">{hint}</p>
    </Card>
  );
}

function StatusField({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-[11px] uppercase tracking-wide text-text-secondary">{label}</dt>
      <dd className="mt-1 truncate font-mono text-xs text-text-primary">{value}</dd>
    </div>
  );
}
