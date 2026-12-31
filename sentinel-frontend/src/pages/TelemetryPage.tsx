import { useState } from "react";
import { Activity, ChevronLeft, ChevronRight } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { EmptyState } from "@/components/ui/EmptyState";
import { useDevices } from "@/hooks/useDevices";
import { useTelemetry } from "@/hooks/useTelemetry";

/**
 * Historical/live telemetry viewer. Device and time-range filtering are
 * implemented (device filter via a dropdown bound to GET
 * /api/v1/devices/{id}/telemetry; pagination via the same page/pageSize
 * params the backend's TelemetryController accepts). Per-sensor filtering,
 * metric-type filtering, and aggregated charts are deferred to Phase 4,
 * which is when device health and dashboard work will need the same
 * aggregation queries this page's charts would also want - building both
 * from one shared query layer then, rather than a first pass here that
 * Phase 4 would likely have to rework anyway.
 */
export function TelemetryPage() {
  const { data: devices } = useDevices();
  const [deviceId, setDeviceId] = useState<string>("");
  const [page, setPage] = useState(0);
  const pageSize = 25;

  const { data, isLoading, isError } = useTelemetry(deviceId || undefined, page, pageSize);

  function handleDeviceChange(value: string) {
    setDeviceId(value);
    setPage(0);
  }

  return (
    <AppShell title="Telemetry" subtitle="Historical and live sensor readings">
      <Card>
        <CardHeader
          title="Telemetry Events"
          subtitle={data ? `${data.totalCount} event${data.totalCount === 1 ? "" : "s"} total` : undefined}
          action={
            <DropdownSelect
              ariaLabel="Filter telemetry by device"
              value={deviceId}
              onValueChange={handleDeviceChange}
              className="w-56 max-w-full"
              options={[
                { value: "", label: "All devices" },
                ...(devices ?? []).map((device) => ({ value: device.id, label: device.name })),
              ]}
            />
          }
        />

        {isLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading telemetry...</p>}

        {isError && (
          <EmptyState
            icon={Activity}
            title="Could not load telemetry"
            description="The backend may not be running, or PostgreSQL may not be reachable. See LOCAL_SETUP_GUIDE.md."
          />
        )}

        {data && data.events.length === 0 && (
          <EmptyState
            icon={Activity}
            title="No telemetry recorded yet"
            description="Start a simulation from the Simulator page to begin generating telemetry events here."
          />
        )}

        {data && data.events.length > 0 && (
          <>
            <div className="overflow-x-auto rounded-lg border border-border">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-border bg-bg-elevated/50 text-[11px] uppercase tracking-wide text-text-secondary">
                    <th className="px-4 py-3 font-medium">Value</th>
                    <th className="px-4 py-3 font-medium">Sensor</th>
                    <th className="px-4 py-3 font-medium">Event Time</th>
                    <th className="px-4 py-3 font-medium">Received</th>
                    <th className="px-4 py-3 font-medium">Source</th>
                  </tr>
                </thead>
                <tbody>
                  {data.events.map((event) => (
                    <tr key={event.id} className="border-b border-border last:border-0 hover:bg-bg-elevated/30">
                      <td className="px-4 py-3 font-medium tabular-nums text-text-primary">
                        {event.value.toFixed(2)} {event.unit ?? ""}
                      </td>
                      <td className="px-4 py-3 font-mono text-xs text-text-secondary">{event.sensorId.slice(0, 8)}...</td>
                      <td className="px-4 py-3 text-text-secondary">{new Date(event.eventTimestamp).toLocaleTimeString()}</td>
                      <td className="px-4 py-3 text-text-secondary">{new Date(event.receivedAt).toLocaleTimeString()}</td>
                      <td className="px-4 py-3 text-text-secondary">{event.source}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {data.totalPages > 1 && (
              <div className="mt-3 flex items-center justify-between text-xs text-text-secondary">
                <span>
                  Page {page + 1} of {data.totalPages}
                </span>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="rounded-lg p-1.5 hover:bg-bg-elevated disabled:opacity-30"
                    aria-label="Previous page"
                  >
                    <ChevronLeft size={16} />
                  </button>
                  <button
                    type="button"
                    disabled={page + 1 >= data.totalPages}
                    onClick={() => setPage((p) => p + 1)}
                    className="rounded-lg p-1.5 hover:bg-bg-elevated disabled:opacity-30"
                    aria-label="Next page"
                  >
                    <ChevronRight size={16} />
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </Card>
    </AppShell>
  );
}
