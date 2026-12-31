import { useMemo, useState, type ReactElement } from "react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { Activity, AlertTriangle, Gauge, Wifi } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { EmptyState } from "@/components/ui/EmptyState";
import { FormField } from "@/components/ui/FormField";
import { useAnalytics } from "@/hooks/useAnalytics";
import type { AnalyticsWindow } from "@/types/analytics";

const chartColor = "#18B7A5";
const chartGrid = "#2a3240";
const tooltipStyle = { background: "#171C26", border: "1px solid #2a3240", borderRadius: 8, color: "#E9EDF4" };

export function AnalyticsPage() {
  const [window, setWindow] = useState<AnalyticsWindow>("7d");
  const [sensorId, setSensorId] = useState("");
  const analytics = useAnalytics(window);
  const data = analytics.data;

  const sensorOptions = useMemo(() => {
    if (!data) return [];
    return [...new Map(data.sensorTrends.map((point) => [point.sensorId, {
      id: point.sensorId,
      label: `${point.sensorName}${point.unit ? ` (${point.unit})` : ""}`,
    }])).values()];
  }, [data]);
  const selectedSensorId = sensorOptions.some((sensor) => sensor.id === sensorId)
    ? sensorId
    : sensorOptions[0]?.id ?? "";
  const selectedSensor = sensorOptions.find((sensor) => sensor.id === selectedSensorId);
  const sensorSeries = data?.sensorTrends
    .filter((point) => point.sensorId === selectedSensorId)
    .map((point) => ({ ...point, label: formatDate(point.at, window) })) ?? [];

  return (
    <AppShell title="Analytics" subtitle="Historical fleet performance and incident trends">
      <div className="mb-4 flex justify-end">
        <FormField label="Reporting window" htmlFor="analytics-window">
          <DropdownSelect id="analytics-window" ariaLabel="Reporting window" value={window}
            onValueChange={(value) => setWindow(value as AnalyticsWindow)} className="w-56 max-w-full"
            options={[
              { value: "24h", label: "Last 24 hours" },
              { value: "7d", label: "Last 7 days" },
              { value: "30d", label: "Last 30 days" },
            ]} />
        </FormField>
      </div>

      {analytics.isLoading && <p className="py-12 text-center text-sm text-text-secondary">Loading persisted analytics...</p>}
      {analytics.isError && <EmptyState icon={Activity} title="Analytics unavailable"
        description={analytics.error instanceof Error ? analytics.error.message : "Could not load analytics from the backend."} />}

      {data && (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <MetricCard icon={Wifi} label="Fleet availability"
              value={`${availability(data.fleet.online, data.fleet.totalDevices)}%`}
              hint={`${data.fleet.online} online · ${data.fleet.offline} offline · ${data.fleet.pending} pending`} />
            <MetricCard icon={Gauge} label="Average health" value={`${data.fleet.averageHealthScore}%`}
              hint="Current explainable fleet health score" />
            <MetricCard icon={Activity} label="Telemetry volume" value={data.telemetry.totalEvents.toLocaleString()}
              hint={`Accepted events in ${window}`} />
            <MetricCard icon={AlertTriangle} label="Incidents" value={String(data.incidents.total)}
              hint={`${data.incidents.critical} critical · ${data.incidents.warning} warning`} />
          </div>

          <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-2">
            <Card>
              <CardHeader title="Telemetry volume" subtitle={`Persisted event counts · ${window}`} />
              <ChartFrame hasData={data.telemetry.volume.length > 0}>
                <AreaChart data={data.telemetry.volume.map((point) => ({ ...point, label: formatDate(point.at, window) }))}>
                  <CartesianGrid stroke={chartGrid} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke="#929BAC" fontSize={10} />
                  <YAxis stroke="#929BAC" fontSize={10} allowDecimals={false} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Area type="monotone" dataKey="count" name="Events" stroke={chartColor} fill={chartColor} fillOpacity={0.2} />
                </AreaChart>
              </ChartFrame>
            </Card>

            <Card>
              <CardHeader title="Incident frequency" subtitle="Incidents created per time bucket" />
              <ChartFrame hasData={data.incidents.frequency.length > 0}>
                <BarChart data={data.incidents.frequency.map((point) => ({ ...point, label: formatDate(point.at, window) }))}>
                  <CartesianGrid stroke={chartGrid} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke="#929BAC" fontSize={10} />
                  <YAxis stroke="#929BAC" fontSize={10} allowDecimals={false} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Bar dataKey="count" name="Incidents" fill="#E9B949" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ChartFrame>
            </Card>

            <Card>
              <CardHeader title="Fleet health trend" subtitle="Five-minute persisted snapshots, averaged by bucket" />
              <ChartFrame hasData={data.healthTrend.length > 0}>
                <LineChart data={data.healthTrend.map((point) => ({ ...point, label: formatDate(point.at, window) }))}>
                  <CartesianGrid stroke={chartGrid} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke="#929BAC" fontSize={10} />
                  <YAxis domain={[0, 100]} stroke="#929BAC" fontSize={10} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Line type="monotone" dataKey="averageScore" name="Health" stroke="#42C6D9" dot={false} />
                </LineChart>
              </ChartFrame>
            </Card>

            <Card>
              <CardHeader title="Sensor trends" subtitle={selectedSensor?.label ?? "Average values from persisted telemetry"}
                action={sensorOptions.length > 1 ? (
                  <DropdownSelect ariaLabel="Sensor trend" value={selectedSensorId}
                    onValueChange={setSensorId} className="w-56 max-w-full"
                    options={sensorOptions.map((sensor) => ({ value: sensor.id, label: sensor.label }))} />
                ) : undefined} />
              <ChartFrame hasData={sensorSeries.length > 0}>
                <LineChart data={sensorSeries}>
                  <CartesianGrid stroke={chartGrid} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke="#929BAC" fontSize={10} />
                  <YAxis stroke="#929BAC" fontSize={10} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Line type="monotone" dataKey="average" name="Average" stroke={chartColor} dot={false} />
                  <Line type="monotone" dataKey="minimum" name="Minimum" stroke="#42C6D9" strokeDasharray="4 4" dot={false} />
                  <Line type="monotone" dataKey="maximum" name="Maximum" stroke="#E9B949" strokeDasharray="4 4" dot={false} />
                </LineChart>
              </ChartFrame>
            </Card>
          </div>

          <div className="mt-4 grid grid-cols-1 gap-4 xl:grid-cols-2">
            <Card>
              <CardHeader title="Device uptime" subtitle="Percentage of time online in the selected window" />
              {data.fleet.uptime.length ? (
                <div className="space-y-3">
                  {data.fleet.uptime.map((device) => (
                    <div key={device.deviceId} className="grid grid-cols-[minmax(0,1fr)_3rem] items-center gap-3">
                      <div>
                        <div className="mb-1 flex justify-between text-xs">
                          <span className="truncate text-text-primary">{device.name}</span>
                          <span className="tabular-nums text-text-secondary">{device.uptimePercent}%</span>
                        </div>
                        <div className="h-1.5 overflow-hidden rounded bg-bg-elevated">
                          <div className="h-full rounded bg-accent-primary" style={{ width: `${device.uptimePercent}%` }} />
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              ) : <p className="py-8 text-center text-xs text-text-secondary">No device status history in this window.</p>}
            </Card>

            <Card>
              <CardHeader title="Problem devices" subtitle="Active anomaly and unresolved incident counts" />
              {data.problematicDevices.length ? (
                <div className="divide-y divide-border">
                  {data.problematicDevices.map((device) => (
                    <div key={device.deviceId} className="flex items-center justify-between gap-3 py-2.5 text-xs">
                      <span className="truncate text-text-primary">{device.name}</span>
                      <span className="shrink-0 text-text-secondary">{device.activeAnomalies} anomalies · {device.unresolvedIncidents} incidents</span>
                    </div>
                  ))}
                </div>
              ) : <p className="py-8 text-center text-xs text-text-secondary">No devices currently have active anomalies or incidents.</p>}
            </Card>
          </div>

          <Card className="mt-4">
            <CardHeader title="Recent anomaly history" subtitle={`${data.historicalAnomalies} anomalies detected in ${window}`} />
            {data.recentAnomalies.length ? (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead><tr className="border-b border-border text-text-secondary">
                    <th className="px-3 py-2">Detected</th><th className="px-3 py-2">Device</th>
                    <th className="px-3 py-2">Rule</th><th className="px-3 py-2">Severity</th><th className="px-3 py-2">Explanation</th>
                  </tr></thead>
                  <tbody>{data.recentAnomalies.map((anomaly) => (
                    <tr key={anomaly.id} className="border-b border-border/60 last:border-0">
                      <td className="whitespace-nowrap px-3 py-2.5 text-text-secondary">{new Date(anomaly.detectedAt).toLocaleString()}</td>
                      <td className="px-3 py-2.5 text-text-primary">{anomaly.deviceName}</td>
                      <td className="px-3 py-2.5 text-text-secondary">{anomaly.rule.replaceAll("_", " ")}</td>
                      <td className={`px-3 py-2.5 ${anomaly.severity === "CRITICAL" ? "text-critical" : "text-warning"}`}>{anomaly.severity}</td>
                      <td className="min-w-64 px-3 py-2.5 text-text-secondary">{anomaly.explanation}</td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            ) : <p className="py-8 text-center text-xs text-text-secondary">No anomalies were detected in this window.</p>}
          </Card>

          <Card className="mt-4">
            <CardHeader title="Processing performance" subtitle="Live ingestion-engine measurements" />
            <div className="grid grid-cols-2 gap-3 md:grid-cols-4 xl:grid-cols-7">
              <SmallMetric label="Submitted" value={data.processing.submitted} />
              <SmallMetric label="Processed" value={data.processing.processed} />
              <SmallMetric label="Rejected" value={data.processing.rejected} />
              <SmallMetric label="Queue" value={`${data.processing.queueDepth}/${data.processing.queueCapacity}`} />
              <SmallMetric label="Workers" value={data.processing.workerCount} />
              <SmallMetric label="Average" value={`${data.processing.averageLatencyMillis} ms`} />
              <SmallMetric label="P95 / P99" value={`${data.processing.p95LatencyMillis} / ${data.processing.p99LatencyMillis} ms`} />
            </div>
          </Card>
        </>
      )}
    </AppShell>
  );
}

function MetricCard({ icon: Icon, label, value, hint }: {
  icon: typeof Wifi; label: string; value: string; hint: string;
}) {
  return (
    <Card>
      <div className="flex justify-between gap-2">
        <div><p className="text-[11px] font-semibold uppercase tracking-wide text-text-secondary">{label}</p>
          <p className="mt-2 text-2xl font-semibold tabular-nums text-text-primary">{value}</p></div>
        <Icon size={18} className="text-accent-primary" />
      </div>
      <p className="mt-2 text-[11px] text-text-secondary">{hint}</p>
    </Card>
  );
}

function ChartFrame({ hasData, children }: { hasData: boolean; children: ReactElement }) {
  return hasData ? (
    <div className="h-64 min-w-0"><ResponsiveContainer width="100%" height="100%">{children}</ResponsiveContainer></div>
  ) : <p className="grid h-64 place-items-center text-xs text-text-secondary">No persisted data for this time range.</p>;
}

function SmallMetric({ label, value }: { label: string; value: string | number }) {
  return <div className="rounded-lg border border-border bg-bg-elevated/40 p-3">
    <p className="text-[10px] uppercase tracking-wide text-text-secondary">{label}</p>
    <p className="mt-1 text-sm font-semibold tabular-nums text-text-primary">{value}</p>
  </div>;
}

function availability(online: number, total: number): number {
  return total ? Math.round((online / total) * 1000) / 10 : 0;
}

function formatDate(value: string, window: AnalyticsWindow): string {
  const date = new Date(value);
  return date.toLocaleString(undefined, window === "24h"
    ? { hour: "2-digit", minute: "2-digit" }
    : { month: "short", day: "numeric" });
}
