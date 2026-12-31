import { useState } from "react";
import { Wifi, AlertTriangle, Activity, Gauge, Server } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { DashboardSchedulingPanel } from "@/components/dashboard/DashboardSchedulingPanel";
import { DeviceStatusBadge } from "@/components/devices/DeviceStatusBadge";
import { usePlatformStatus } from "@/hooks/usePlatformStatus";
import { useFleetSummary } from "@/hooks/useHealth";
import { useDevices } from "@/hooks/useDevices";
import { useAnomalies } from "@/hooks/useIncidents";
import { useTelemetry } from "@/hooks/useTelemetry";
import { useAnomalyScheduling } from "@/hooks/useAnomalyScheduling";

/**
 * Fleet dashboard backed by live fleet, anomaly, device, and telemetry APIs.
 */
export function DashboardPage() {
  const [platformTab, setPlatformTab] = useState<"status" | "scheduling">("status");
  const { data: status } = usePlatformStatus();
  const { data: fleetSummary, isLoading: summaryLoading } = useFleetSummary();
  const { data: devices, isLoading: devicesLoading } = useDevices();
  const { data: activeAnomalies, isLoading: anomaliesLoading } = useAnomalies({ active: true });
  const { data: telemetry, isLoading: telemetryLoading, isError: telemetryError } = useTelemetry(undefined, 0, 6);
  const schedulingQuery = useAnomalyScheduling(platformTab === "scheduling");
  const deviceById = new Map((devices ?? []).map((device) => [device.id, device]));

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
          value={anomaliesLoading ? "—" : String(activeAnomalies?.length ?? 0)}
          hint="Persisted active anomaly conditions"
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
          <CardHeader title="Telemetry" subtitle="Latest readings · refreshes every 3 seconds" />
          {telemetryLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading telemetry...</p>}
          {telemetryError && (
            <EmptyState
              icon={Activity}
              title="Could not load telemetry"
              description="Check the backend connection and try again."
            />
          )}
          {telemetry && telemetry.events.length === 0 && (
            <EmptyState
              icon={Activity}
              title="No telemetry received yet"
              description="A registered device does not generate readings by itself. Start a simulation to see live data; physical-device ingestion is not connected yet."
            />
          )}
          {telemetry && telemetry.events.length > 0 && (
            <div className="divide-y divide-border">
              {telemetry.events.map((event) => {
                const device = deviceById.get(event.deviceId);
                const sensor = device?.sensors.find((item) => item.id === event.sensorId);
                return (
                  <div key={event.id} className="flex items-center justify-between gap-3 py-3 first:pt-0 last:pb-0">
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-text-primary">
                        {sensor?.name ?? `Sensor ${event.sensorId.slice(0, 8)}`}
                      </p>
                      <p className="truncate text-xs text-text-secondary">
                        {device?.name ?? `Device ${event.deviceId.slice(0, 8)}`} · {new Date(event.eventTimestamp).toLocaleTimeString()}
                      </p>
                    </div>
                    <div className="shrink-0 text-right">
                      <p className="text-sm font-semibold tabular-nums text-text-primary">
                        {event.value.toLocaleString(undefined, { maximumFractionDigits: 2 })} {event.unit ?? ""}
                      </p>
                      <p className="text-[10px] text-text-secondary">{event.source}</p>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </Card>

        <Card>
          <CardHeader title="Platform Status" subtitle="Live connection to the Sentinel backend" />
          <div className="mb-4 flex flex-wrap gap-2" role="tablist" aria-label="Platform status panels">
            <button
              type="button"
              role="tab"
              aria-selected={platformTab === "status"}
              onClick={() => setPlatformTab("status")}
              className={`rounded-lg border px-3 py-2 text-xs font-medium transition-colors ${
                platformTab === "status"
                  ? "border-accent-primary/50 bg-accent-primary/10 text-accent-primary"
                  : "border-border bg-bg-main/40 text-text-secondary hover:text-text-primary"
              }`}
            >
              Platform
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={platformTab === "scheduling"}
              onClick={() => setPlatformTab("scheduling")}
              className={`rounded-lg border px-3 py-2 text-xs font-medium transition-colors ${
                platformTab === "scheduling"
                  ? "border-accent-primary/50 bg-accent-primary/10 text-accent-primary"
                  : "border-border bg-bg-main/40 text-text-secondary hover:text-text-primary"
              }`}
            >
              Scheduling
            </button>
          </div>
          {platformTab === "status" && (
            <div role="tabpanel" aria-label="Platform">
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
            </div>
          )}
          {platformTab === "scheduling" && (
            <div role="tabpanel" aria-label="Scheduling">
              {schedulingQuery.isLoading && (
                <p className="py-6 text-center text-xs text-text-secondary">Loading live scheduler details...</p>
              )}
              {schedulingQuery.isError && (
                <EmptyState
                  icon={Activity}
                  title="Scheduler details unavailable"
                  description="Could not load the active anomaly scheduler. Check the backend connection."
                />
              )}
              {schedulingQuery.data && (
                <DashboardSchedulingPanel snapshot={schedulingQuery.data} />
              )}
            </div>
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
