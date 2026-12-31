import { useEffect, useMemo, useState, type ReactElement } from "react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { Activity, AlertTriangle, ChevronLeft, ChevronRight, Gauge, Trash2, Wifi } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { EmptyState } from "@/components/ui/EmptyState";
import { FormField } from "@/components/ui/FormField";
import { Button } from "@/components/ui/Button";
import { Modal } from "@/components/ui/Modal";
import { useAnalytics, useClearAnomalyHistory } from "@/hooks/useAnalytics";
import type { AnalyticsWindow } from "@/types/analytics";

const chartColor = "#18B7A5";
const chartGrid = "#2a3240";
const tooltipStyle = { background: "#171C26", border: "1px solid #2a3240", borderRadius: 8, color: "#E9EDF4" };

export function AnalyticsPage() {
  const [window, setWindow] = useState<AnalyticsWindow>("7d");
  const [sensorId, setSensorId] = useState("");
  const [anomalyPage, setAnomalyPage] = useState(0);
  const [clearHistoryOpen, setClearHistoryOpen] = useState(false);
  const clearHistory = useClearAnomalyHistory();
  const analytics = useAnalytics(window, anomalyPage);
  const data = analytics.data;
  const anomalyPageCount = Math.max(1, Math.ceil((data?.historicalAnomalies ?? 0) / 10));

  useEffect(() => {
    if (anomalyPage >= anomalyPageCount) setAnomalyPage(Math.max(0, anomalyPageCount - 1));
  }, [anomalyPage, anomalyPageCount]);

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
  const incidentFrequencyData = useMemo(() => {
    if (!data) return [];
    const points = new Map<string, { at: string; label: string; created: number; reopened: number }>();
    for (const point of data.incidents.frequency) {
      points.set(point.at, { at: point.at, label: formatDate(point.at, window), created: point.count, reopened: 0 });
    }
    // The frontend may be served before the backend is restarted after an
    // upgrade. Older analytics responses do not include reopen activity yet.
    for (const point of data.incidents.reopenedFrequency ?? []) {
      const existing = points.get(point.at) ?? {
        at: point.at, label: formatDate(point.at, window), created: 0, reopened: 0,
      };
      points.set(point.at, { ...existing, reopened: point.count });
    }
    return [...points.values()].sort((a, b) => a.at.localeCompare(b.at));
  }, [data, window]);
  const sensorSeries = data?.sensorTrends
    .filter((point) => point.sensorId === selectedSensorId)
    .map((point) => ({ ...point, label: formatDate(point.at, window) })) ?? [];

  return (
    <AppShell title="Analytics" subtitle="Historical fleet performance and incident trends">
      <div className="mb-4 flex justify-end">
        <FormField label="Reporting window" htmlFor="analytics-window">
          <DropdownSelect id="analytics-window" ariaLabel="Reporting window" value={window}
            onValueChange={(value) => { setWindow(value as AnalyticsWindow); setAnomalyPage(0); }} className="w-56 max-w-full"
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
              hint={`${data.incidents.critical} critical · ${data.incidents.warning} warning · ${data.incidents.reopened ?? 0} reopened`} />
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
              <CardHeader title="Incident activity" subtitle="Created and reopened incidents per time bucket" />
              <ChartFrame hasData={incidentFrequencyData.length > 0}>
                <BarChart data={incidentFrequencyData}>
                  <CartesianGrid stroke={chartGrid} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke="#929BAC" fontSize={10} />
                  <YAxis stroke="#929BAC" fontSize={10} allowDecimals={false} />
                  <Tooltip contentStyle={tooltipStyle} />
                  <Legend />
                  <Bar dataKey="created" name="Created" fill="#E9B949" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="reopened" name="Reopened" fill="#E96572" radius={[4, 4, 0, 0]} />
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
            <CardHeader title="Recent anomaly history" subtitle={`${data.historicalAnomalies} anomalies detected in ${window}`}
              action={<Button variant="danger" className="px-3 py-1.5 text-xs" onClick={() => setClearHistoryOpen(true)}>
                <Trash2 size={14} /> Clear history
              </Button>} />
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
            <div className="mt-3 flex items-center justify-between border-t border-border pt-3">
              <p className="text-xs text-text-secondary">
                Page {Math.min(anomalyPage + 1, anomalyPageCount)} of {anomalyPageCount} · 10 per page
              </p>
              <div className="flex gap-2">
                <Button variant="secondary" className="px-2.5 py-1.5 text-xs" disabled={anomalyPage === 0 || analytics.isFetching}
                  onClick={() => setAnomalyPage((page) => Math.max(0, page - 1))}>
                  <ChevronLeft size={14} /> Previous
                </Button>
                <Button variant="secondary" className="px-2.5 py-1.5 text-xs"
                  disabled={anomalyPage + 1 >= anomalyPageCount || analytics.isFetching}
                  onClick={() => setAnomalyPage((page) => Math.min(anomalyPageCount - 1, page + 1))}>
                  Next <ChevronRight size={14} />
                </Button>
              </div>
            </div>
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

      <Modal open={clearHistoryOpen} onClose={() => setClearHistoryOpen(false)} title="Clear anomaly history?">
        <p className="text-sm leading-6 text-text-secondary">
          This permanently removes anomaly history across all reporting windows and clears anomaly links from existing incidents. Incident records and telemetry remain. New anomalies can appear again when more telemetry is processed.
        </p>
        {clearHistory.isError && <p role="alert" className="mt-3 rounded-lg border border-critical/30 bg-critical/10 px-3 py-2 text-xs text-critical">{clearHistory.error.message}</p>}
        <div className="mt-5 flex justify-end gap-2">
          <Button variant="secondary" disabled={clearHistory.isPending} onClick={() => setClearHistoryOpen(false)}>Cancel</Button>
          <Button variant="danger" loading={clearHistory.isPending} onClick={() => clearHistory.mutate(undefined, {
            onSuccess: () => { setClearHistoryOpen(false); setAnomalyPage(0); },
          })}>Clear anomaly history</Button>
        </div>
      </Modal>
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
