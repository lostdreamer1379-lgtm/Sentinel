import { apiFetch } from "@/lib/api";
import type {
  Anomaly,
  AnomalyRuleSetting,
  AnomalySeverity,
  Incident,
  IncidentSeverity,
  IncidentStatus,
} from "@/types/incident";

export interface IncidentFilters {
  deviceId?: string;
  severity?: IncidentSeverity;
  status?: IncidentStatus;
}

export interface AnomalyFilters {
  deviceId?: string;
  severity?: AnomalySeverity;
  active?: boolean;
}

function toQueryString(filters: object): string {
  const query = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== undefined) query.set(key, String(value));
  });
  const result = query.toString();
  return result ? `?${result}` : "";
}

export function fetchIncidents(filters: IncidentFilters = {}): Promise<Incident[]> {
  return apiFetch<Incident[]>(`/api/v1/incidents${toQueryString(filters)}`);
}

export function clearAllIncidents(): Promise<void> {
  return apiFetch<void>("/api/v1/incidents", { method: "DELETE" });
}

export function fetchIncident(id: string): Promise<Incident> {
  return apiFetch<Incident>(`/api/v1/incidents/${id}`);
}

export function fetchAnomalies(filters: AnomalyFilters = {}): Promise<Anomaly[]> {
  return apiFetch<Anomaly[]>(`/api/v1/anomalies${toQueryString(filters)}`);
}

export function fetchAnomalyRules(): Promise<AnomalyRuleSetting[]> {
  return apiFetch<AnomalyRuleSetting[]>("/api/v1/anomaly-rules");
}

export function updateAnomalyRule(rule: AnomalyRuleSetting["rule"], enabled: boolean): Promise<AnomalyRuleSetting> {
  return apiFetch<AnomalyRuleSetting>(`/api/v1/anomaly-rules/${rule}`, {
    method: "PUT",
    body: JSON.stringify({ enabled }),
  });
}

export function acknowledgeIncident(id: string): Promise<Incident> {
  return action(id, "acknowledge", {});
}

export function investigateIncident(id: string): Promise<Incident> {
  return action(id, "investigate", {});
}

export function assignIncident(id: string, assignee: string): Promise<Incident> {
  return action(id, "assign", { assignee });
}

export function addIncidentComment(id: string, message: string): Promise<Incident> {
  return action(id, "comments", { message });
}

export function resolveIncident(id: string, note: string): Promise<Incident> {
  return action(id, "resolve", { note });
}

export function reopenIncident(id: string, note: string): Promise<Incident> {
  return action(id, "reopen", { note });
}

function action(id: string, path: string, body: Record<string, string>): Promise<Incident> {
  return apiFetch<Incident>(`/api/v1/incidents/${id}/${path}`, {
    method: "POST",
    body: JSON.stringify(body),
  });
}
