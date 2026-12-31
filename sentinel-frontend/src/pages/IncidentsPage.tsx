import { useState, type ReactNode } from "react";
import { useAuth } from "@/auth/AuthContext";
import { Activity, AlertTriangle, Check, Clock3, Gauge, MessageSquare, ShieldAlert } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Button } from "@/components/ui/Button";
import { Card, CardHeader } from "@/components/ui/Card";
import { AnomalySchedulingView } from "@/components/incidents/AnomalySchedulingView";
import { DropdownSelect, type DropdownOption } from "@/components/ui/DropdownSelect";
import { EmptyState } from "@/components/ui/EmptyState";
import { FormField, inputClassName } from "@/components/ui/FormField";
import { useDevices } from "@/hooks/useDevices";
import { useAnomalies, useAnomalyRules, useIncident, useIncidentActions, useIncidents } from "@/hooks/useIncidents";
import { useAnomalyScheduling, useUpdateAnomalyScheduling } from "@/hooks/useAnomalyScheduling";
import type { Anomaly, Incident, IncidentSeverity, IncidentStatus } from "@/types/incident";
import type { AnomalySchedulingAlgorithm } from "@/types/anomaly-scheduling";

type View = "incidents" | "anomalies" | "rules" | "scheduling";

const SEVERITY_OPTIONS: DropdownOption[] = [
  { value: "", label: "All severity" },
  { value: "CRITICAL", label: "Critical" },
  { value: "WARNING", label: "Warning" },
];
const INCIDENT_STATUS_OPTIONS: DropdownOption[] = [
  { value: "", label: "All status" },
  { value: "OPEN", label: "Open" },
  { value: "ACKNOWLEDGED", label: "Acknowledged" },
  { value: "INVESTIGATING", label: "Investigating" },
  { value: "REOPENED", label: "Reopened" },
  { value: "RESOLVED", label: "Resolved" },
];
const ANOMALY_ACTIVITY_OPTIONS: DropdownOption[] = [
  { value: "active", label: "Active only" },
  { value: "resolved", label: "Resolved only" },
  { value: "all", label: "All activity" },
];

export function IncidentsPage() {
  const { user } = useAuth();
  const [view, setView] = useState<View>("incidents");
  const [severity, setSeverity] = useState<IncidentSeverity | "">("");
  const [status, setStatus] = useState<IncidentStatus | "">("");
  const [activeFilter, setActiveFilter] = useState<"active" | "resolved" | "all">("active");
  const [anomalySeverity, setAnomalySeverity] = useState<IncidentSeverity | "">("");
  const [selectedId, setSelectedId] = useState<string>();

  const incidentQuery = useIncidents(
    { severity: severity || undefined, status: status || undefined },
    view === "incidents",
  );
  const selectedFromList = incidentQuery.data?.find((incident) => incident.id === selectedId);
  const activeIncidentId = selectedFromList?.id ?? incidentQuery.data?.[0]?.id;
  const detailQuery = useIncident(activeIncidentId, view === "incidents");
  const incident = detailQuery.data;
  const { data: devices } = useDevices();
  const deviceNames = new Map((devices ?? []).map((device) => [device.id, device.name]));
  const anomaliesQuery = useAnomalies({
    active: activeFilter === "all" ? undefined : activeFilter === "active",
    severity: anomalySeverity || undefined,
  }, view === "anomalies");
  const rulesQuery = useAnomalyRules(view === "rules");
  const schedulingQuery = useAnomalyScheduling(view === "scheduling");
  const schedulingUpdate = useUpdateAnomalyScheduling();

  return (
    <AppShell title="Incidents" subtitle="Investigate explainable anomalies and coordinate resolution">
      <div className="mb-4 flex flex-wrap gap-2">
        <ViewButton active={view === "incidents"} onClick={() => setView("incidents")}>
          <AlertTriangle size={15} /> Incidents
        </ViewButton>
        <ViewButton active={view === "anomalies"} onClick={() => setView("anomalies")}>
          <Activity size={15} /> Anomalies
        </ViewButton>
        <ViewButton active={view === "rules"} onClick={() => setView("rules")}>
          <ShieldAlert size={15} /> Detection rules
        </ViewButton>
        <ViewButton active={view === "scheduling"} onClick={() => setView("scheduling")}>
          <Gauge size={15} /> Scheduling
        </ViewButton>
      </div>

      {view === "incidents" && (
        <div className="grid grid-cols-1 gap-4 xl:grid-cols-[minmax(300px,0.8fr)_minmax(480px,1.6fr)]">
          <Card>
            <CardHeader
              title="Incident queue"
              subtitle={incidentQuery.data ? `${incidentQuery.data.length} matching incidents` : "Correlated operational issues"}
            />
            <div className="mb-4 grid grid-cols-2 gap-2">
              <DropdownSelect
                ariaLabel="Filter incident severity"
                value={severity}
                onValueChange={(value) => setSeverity(value as IncidentSeverity | "")}
                options={SEVERITY_OPTIONS}
                className="w-full min-w-0"
              />
              <DropdownSelect
                ariaLabel="Filter incident status"
                value={status}
                onValueChange={(value) => setStatus(value as IncidentStatus | "")}
                options={INCIDENT_STATUS_OPTIONS}
                className="w-full min-w-0"
              />
            </div>
            {incidentQuery.isLoading && <LoadingText />}
            {incidentQuery.isError && <ErrorText message="Could not load incidents. Check the backend connection." />}
            {incidentQuery.data?.length === 0 && (
              <EmptyState
                icon={Check}
                title="No matching incidents"
                description="Abnormal simulation readings create incidents automatically; adjust the filters or run a threshold-crossing scenario."
              />
            )}
            {incidentQuery.data && incidentQuery.data.length > 0 && (
              <div className="divide-y divide-border">
                {incidentQuery.data.map((item) => (
                  <IncidentListItem
                    key={item.id}
                    incident={item}
                    selected={item.id === activeIncidentId}
                    deviceName={deviceNames.get(item.deviceId)}
                    onClick={() => setSelectedId(item.id)}
                  />
                ))}
              </div>
            )}
          </Card>

          <IncidentDetail
            incident={incident}
            isLoading={detailQuery.isLoading}
            isError={detailQuery.isError}
            deviceName={incident ? deviceNames.get(incident.deviceId) : undefined}
          />
        </div>
      )}

      {view === "anomalies" && (
        <AnomalyView
          anomalies={anomaliesQuery.data}
          isLoading={anomaliesQuery.isLoading}
          isError={anomaliesQuery.isError}
          activeFilter={activeFilter}
          severity={anomalySeverity}
          onActiveFilterChange={setActiveFilter}
          onSeverityChange={setAnomalySeverity}
          deviceNames={deviceNames}
        />
      )}

      {view === "rules" && (
        <Card>
          <CardHeader title="Detection rules" subtitle="Rule settings are configurable in sentinel.anomaly-detection in application.yml" />
          {rulesQuery.isLoading && <LoadingText />}
          {rulesQuery.isError && <ErrorText message="Could not load detection rule settings." />}
          {rulesQuery.data && (
            <div className="grid gap-3 md:grid-cols-2">
              {rulesQuery.data.map((rule) => (
                <div key={rule.rule} className="rounded-lg border border-border bg-bg-elevated/40 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="text-sm font-semibold text-text-primary">{formatLabel(rule.rule)}</p>
                      <p className="mt-1 text-xs text-text-secondary">{ruleDescription(rule.rule)}</p>
                    </div>
                    <span className={rule.enabled ? "text-xs font-medium text-success" : "text-xs text-text-secondary"}>
                      {rule.enabled ? "Enabled" : "Disabled"}
                    </span>
                  </div>
                  <dl className="mt-3 space-y-1 border-t border-border pt-3">
                    {Object.entries(rule.parameters).map(([key, value]) => (
                      <div key={key} className="flex justify-between gap-3 text-xs">
                        <dt className="text-text-secondary">{formatLabel(key)}</dt>
                        <dd className="text-right text-text-primary">{value}</dd>
                      </div>
                    ))}
                  </dl>
                </div>
              ))}
            </div>
          )}
        </Card>
      )}

      {view === "scheduling" && (
        <AnomalySchedulingView
          snapshot={schedulingQuery.data}
          isLoading={schedulingQuery.isLoading}
          isError={schedulingQuery.isError}
          isPending={schedulingUpdate.isPending}
          updateError={schedulingUpdate.isError ? schedulingUpdate.error.message : undefined}
          canManage={user?.role !== "VIEWER"}
          onEnableAuto={() => schedulingUpdate.mutate({
            mode: "AUTO",
            algorithm: schedulingQuery.data?.selectedAlgorithm ?? "FIFO",
          })}
          onSelectAlgorithm={(algorithm: AnomalySchedulingAlgorithm) =>
            schedulingUpdate.mutate({ mode: "MANUAL", algorithm })}
        />
      )}
    </AppShell>
  );
}

function IncidentDetail({
  incident,
  isLoading,
  isError,
  deviceName,
}: {
  incident?: Incident;
  isLoading: boolean;
  isError: boolean;
  deviceName?: string;
}) {
  const { user } = useAuth();
  const [assignee, setAssignee] = useState("");
  const [comment, setComment] = useState("");
  const [resolutionNote, setResolutionNote] = useState("");
  const actions = useIncidentActions(incident?.id ?? "");
  const mutations = [
    actions.acknowledge,
    actions.investigate,
    actions.assign,
    actions.comment,
    actions.resolve,
    actions.reopen,
  ];
  const mutationError = mutations.find((mutation) => mutation.isError)?.error;
  const pending = mutations.some((mutation) => mutation.isPending);

  if (isLoading) return <Card><LoadingText /></Card>;
  if (isError) return <Card><ErrorText message="Could not load incident details." /></Card>;
  if (!incident) {
    return (
      <Card>
        <EmptyState icon={AlertTriangle} title="Select an incident" description="Choose an incident to inspect its evidence and manage its lifecycle." />
      </Card>
    );
  }

  const active = incident.status !== "RESOLVED";
  const canOperate = user?.role !== "VIEWER";
  return (
    <Card>
      <CardHeader
        title={incident.title}
        subtitle={`Created ${formatDate(incident.createdAt)} · ${deviceName ?? shortId(incident.deviceId)}`}
        action={<SeverityBadge severity={incident.severity} />}
      />
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1.1fr)_minmax(250px,0.9fr)]">
        <div className="space-y-4">
          <section className="rounded-lg border border-border bg-bg-elevated/40 p-4">
            <div className="flex flex-wrap items-center gap-2">
              <StatusBadge status={incident.status} />
              <span className="text-xs text-text-secondary">Rule: {formatLabel(incident.detectionSource)}</span>
            </div>
            <p className="mt-3 text-sm leading-6 text-text-primary">{incident.description}</p>
            <dl className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <Meta label="Device" value={deviceName ?? incident.deviceId} />
              <Meta label="Sensor" value={incident.sensorId ? shortId(incident.sensorId) : "Device-level"} />
              <Meta label="Assigned to" value={incident.assignee ?? "Unassigned"} />
              <Meta label="Related events" value={String(incident.eventIds.length)} />
            </dl>
          </section>

          <section>
            <h3 className="mb-2 flex items-center gap-2 text-sm font-semibold text-text-primary">
              <Clock3 size={15} /> Activity timeline
            </h3>
            {incident.history.length === 0 ? (
              <p className="text-xs text-text-secondary">No activity recorded.</p>
            ) : (
              <ol className="space-y-2 border-l border-border pl-4">
                {[...incident.history].reverse().map((entry) => (
                  <li key={entry.id} className="relative">
                    <span className="absolute -left-[21px] top-1.5 h-2 w-2 rounded-full bg-accent-primary" />
                    <p className="text-xs font-medium text-text-primary">{formatLabel(entry.action)} <span className="font-normal text-text-secondary">by {entry.actor}</span></p>
                    {entry.note && <p className="mt-1 break-words text-xs text-text-secondary">{entry.note}</p>}
                    <time className="mt-1 block text-[11px] text-text-secondary/70">{formatDate(entry.occurredAt)}</time>
                  </li>
                ))}
              </ol>
            )}
          </section>
        </div>

        <div className="space-y-4">
          {canOperate && <section className="rounded-lg border border-border bg-bg-elevated/40 p-4">
            <h3 className="mb-3 text-sm font-semibold text-text-primary">Operator actions</h3>
            <p className="mb-3 text-xs text-text-secondary">Actions are recorded as {user?.username} from your signed-in account.</p>
            <div className="mt-3 flex flex-wrap gap-2">
              {(incident.status === "OPEN" || incident.status === "REOPENED") && (
                <Button disabled={pending} onClick={() => actions.acknowledge.mutate()}>Acknowledge</Button>
              )}
              {active && incident.status !== "INVESTIGATING" && (
                <Button variant="secondary" disabled={pending} onClick={() => actions.investigate.mutate()}>
                  Investigate
                </Button>
              )}
              {active && (
                <Button variant="danger" disabled={pending} onClick={() => actions.resolve.mutate({ note: resolutionNote.trim() })}>
                  Resolve
                </Button>
              )}
              {incident.status === "RESOLVED" && (
                <Button variant="secondary" disabled={pending} onClick={() => actions.reopen.mutate({ note: resolutionNote.trim() })}>
                  Reopen
                </Button>
              )}
            </div>
            {(active || incident.status === "RESOLVED") && (
              <div className="mt-3">
                <FormField label={incident.status === "RESOLVED" ? "Reopen note" : "Resolution note"} htmlFor="incident-resolution-note">
                  <textarea id="incident-resolution-note" value={resolutionNote} onChange={(event) => setResolutionNote(event.target.value)} className={inputClassName + " min-h-16 resize-y"} maxLength={2000} />
                </FormField>
              </div>
            )}
            {active && (
              <div className="mt-4 border-t border-border pt-4">
                <FormField label="Assign to" htmlFor="incident-assignee">
                  <div className="flex gap-2">
                    <input id="incident-assignee" value={assignee} onChange={(event) => setAssignee(event.target.value)} className={inputClassName} maxLength={200} placeholder="Operator or team" />
                    <Button variant="secondary" disabled={!assignee.trim() || pending}
                      onClick={() => actions.assign.mutate({ assignee: assignee.trim() }, { onSuccess: () => setAssignee("") })}>Assign</Button>
                  </div>
                </FormField>
              </div>
            )}
          </section>}

          <section className="rounded-lg border border-border bg-bg-elevated/40 p-4">
            <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-text-primary"><MessageSquare size={15} /> Comments</h3>
            <div className="space-y-2">
              {incident.comments.map((item) => (
                <div key={item.id} className="rounded-md border border-border bg-bg-main/50 p-3">
                  <div className="flex justify-between gap-2 text-xs">
                    <span className="font-medium text-text-primary">{item.author}</span>
                    <time className="text-text-secondary">{formatDate(item.createdAt)}</time>
                  </div>
                  <p className="mt-2 whitespace-pre-wrap text-xs leading-5 text-text-secondary">{item.message}</p>
                </div>
              ))}
              {incident.comments.length === 0 && <p className="text-xs text-text-secondary">No comments yet.</p>}
            </div>
            {canOperate && <div className="mt-3">
              <FormField label="Add a comment" htmlFor="incident-comment">
                <textarea id="incident-comment" value={comment} onChange={(event) => setComment(event.target.value)} className={inputClassName + " min-h-20 resize-y"} maxLength={2000} />
              </FormField>
            </div>}
            {canOperate && <Button className="mt-2" variant="secondary" disabled={!comment.trim() || pending}
              onClick={() => actions.comment.mutate({ message: comment.trim() }, { onSuccess: () => setComment("") })}>Add comment</Button>}
          </section>
        </div>
      </div>
      {mutationError && <ErrorText message={mutationError instanceof Error ? mutationError.message : "Incident action failed."} />}
    </Card>
  );
}

function AnomalyView({
  anomalies,
  isLoading,
  isError,
  activeFilter,
  severity,
  onActiveFilterChange,
  onSeverityChange,
  deviceNames,
}: {
  anomalies?: Anomaly[];
  isLoading: boolean;
  isError: boolean;
  activeFilter: "active" | "resolved" | "all";
  severity: IncidentSeverity | "";
  onActiveFilterChange: (value: "active" | "resolved" | "all") => void;
  onSeverityChange: (value: IncidentSeverity | "") => void;
  deviceNames: Map<string, string>;
}) {
  return (
    <Card>
      <CardHeader
        title="Detected anomalies"
        subtitle={anomalies ? `${anomalies.length} matching detections` : "Rule-based, explainable detection records"}
        action={
          <div className="flex gap-2">
            <DropdownSelect
              ariaLabel="Filter anomaly activity"
              value={activeFilter}
              onValueChange={(value) => onActiveFilterChange(value as "active" | "resolved" | "all")}
              options={ANOMALY_ACTIVITY_OPTIONS}
              className="w-36"
            />
            <DropdownSelect
              ariaLabel="Filter anomaly severity"
              value={severity}
              onValueChange={(value) => onSeverityChange(value as IncidentSeverity | "")}
              options={SEVERITY_OPTIONS}
              className="w-36"
            />
          </div>
        }
      />
      {isLoading && <LoadingText />}
      {isError && <ErrorText message="Could not load anomaly records." />}
      {anomalies?.length === 0 && (
        <EmptyState icon={Activity} title="No matching anomalies" description="Threshold-crossing and telemetry health rules will appear here when triggered." />
      )}
      {anomalies && anomalies.length > 0 && (
        <div className="overflow-x-auto rounded-lg border border-border">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-border bg-bg-elevated/50 text-[11px] uppercase tracking-wide text-text-secondary">
                <th className="px-4 py-3 font-medium">Rule / explanation</th>
                <th className="px-4 py-3 font-medium">Device / sensor</th>
                <th className="px-4 py-3 font-medium">Severity</th>
                <th className="px-4 py-3 font-medium">Observed</th>
                <th className="px-4 py-3 font-medium">Occurrences</th>
                <th className="px-4 py-3 font-medium">Last detected</th>
              </tr>
            </thead>
            <tbody>
              {anomalies.map((anomaly) => (
                <tr key={anomaly.id} className="border-b border-border last:border-0 align-top">
                  <td className="max-w-xl px-4 py-3">
                    <p className="font-medium text-text-primary">{formatLabel(anomaly.rule)}</p>
                    <p className="mt-1 text-xs leading-5 text-text-secondary">{anomaly.explanation}</p>
                    <p className="mt-1 text-[11px] text-text-secondary/70">Expected: {anomaly.expectedRange ?? "device state"} · {anomaly.active ? "Active" : "Resolved"}</p>
                  </td>
                  <td className="px-4 py-3 text-xs text-text-secondary">
                    <p>{deviceNames.get(anomaly.deviceId) ?? shortId(anomaly.deviceId)}</p>
                    <p className="mt-1">{anomaly.sensorId ? shortId(anomaly.sensorId) : "Device-level"}</p>
                  </td>
                  <td className="px-4 py-3"><SeverityBadge severity={anomaly.severity} /></td>
                  <td className="px-4 py-3 tabular-nums text-text-primary">{anomaly.observedValue ?? "—"}</td>
                  <td className="px-4 py-3 tabular-nums text-text-secondary">{anomaly.occurrenceCount}</td>
                  <td className="px-4 py-3 text-xs text-text-secondary">{formatDate(anomaly.lastDetectedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  );
}

function IncidentListItem({
  incident,
  selected,
  deviceName,
  onClick,
}: {
  incident: Incident;
  selected: boolean;
  deviceName?: string;
  onClick: () => void;
}) {
  return (
    <button type="button" onClick={onClick}
      className={`w-full px-4 py-3 text-left transition-colors hover:bg-bg-elevated/60 ${selected ? "bg-bg-elevated/60" : ""}`}>
      <div className="flex items-start justify-between gap-3">
        <p className="line-clamp-2 text-sm font-medium text-text-primary">{incident.title}</p>
        <SeverityBadge severity={incident.severity} />
      </div>
      <p className="mt-1 line-clamp-2 text-xs text-text-secondary">{incident.description}</p>
      <div className="mt-2 flex flex-wrap items-center gap-2">
        <StatusBadge status={incident.status} />
        <span className="text-[11px] text-text-secondary">{deviceName ?? shortId(incident.deviceId)}</span>
        <time className="ml-auto text-[11px] text-text-secondary/70">{formatDate(incident.updatedAt)}</time>
      </div>
    </button>
  );
}

function ViewButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button type="button" onClick={onClick}
      className={`inline-flex items-center gap-2 rounded-lg border px-3 py-2 text-sm transition-colors ${active ? "border-accent-primary/50 bg-accent-primary/10 text-accent-primary" : "border-border bg-bg-card text-text-secondary hover:text-text-primary"}`}>
      {children}
    </button>
  );
}

function SeverityBadge({ severity }: { severity: IncidentSeverity }) {
  const className = severity === "CRITICAL" ? "bg-critical/15 text-critical" : "bg-warning/15 text-warning";
  return <span className={`inline-flex whitespace-nowrap rounded-full px-2 py-1 text-[10px] font-semibold uppercase tracking-wide ${className}`}>{severity}</span>;
}

function StatusBadge({ status }: { status: IncidentStatus }) {
  const colors: Record<IncidentStatus, string> = {
    OPEN: "bg-critical/15 text-critical",
    ACKNOWLEDGED: "bg-warning/15 text-warning",
    INVESTIGATING: "bg-accent-secondary/15 text-accent-secondary",
    RESOLVED: "bg-success/15 text-success",
    REOPENED: "bg-critical/15 text-critical",
  };
  return <span className={`rounded-full px-2 py-1 text-[10px] font-semibold uppercase tracking-wide ${colors[status]}`}>{formatLabel(status)}</span>;
}

function Meta({ label, value }: { label: string; value: string }) {
  return <div className="min-w-0"><dt className="text-[10px] uppercase tracking-wide text-text-secondary">{label}</dt><dd className="mt-1 truncate text-xs text-text-primary">{value}</dd></div>;
}

function LoadingText() {
  return <p className="py-8 text-center text-xs text-text-secondary">Loading...</p>;
}

function ErrorText({ message }: { message: string }) {
  return <p role="alert" className="my-3 rounded-lg border border-critical/30 bg-critical/10 px-3 py-2 text-xs text-critical">{message}</p>;
}

function formatLabel(value: string): string {
  return value.toLowerCase().replaceAll("_", " ").replace(/\b\w/g, (letter) => letter.toUpperCase());
}

function shortId(value: string): string {
  return `${value.slice(0, 8)}…`;
}

function formatDate(value: string): string {
  return new Date(value).toLocaleString();
}

function ruleDescription(rule: string): string {
  const descriptions: Record<string, string> = {
    THRESHOLD_VIOLATION: "Uses configured per-sensor warning and critical thresholds.",
    SPIKE: "Flags a reading that jumps beyond the configured absolute or relative delta.",
    SUSTAINED_VIOLATION: "Escalates a threshold condition after consecutive readings.",
    MISSING_HEARTBEAT: "Detects offline or not-yet-connected devices after their grace window.",
    STALE_TELEMETRY: "Detects sensors whose latest reading exceeds the freshness window.",
    SENSOR_MALFUNCTION: "Detects readings outside a sensor's configured minimum and maximum.",
    BATTERY_DEPLETION: "Flags battery readings at or below the critical percentage.",
  };
  return descriptions[rule] ?? "Deterministic anomaly rule.";
}
