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

export function fetchIncident(id: string): Promise<Incident> {
  return apiFetch<Incident>(`/api/v1/incidents/${id}`);
}

export function fetchAnomalies(filters: AnomalyFilters = {}): Promise<Anomaly[]> {
  return apiFetch<Anomaly[]>(`/api/v1/anomalies${toQueryString(filters)}`);
}

export function fetchAnomalyRules(): Promise<AnomalyRuleSetting[]> {
  return apiFetch<AnomalyRuleSetting[]>("/api/v1/anomaly-rules");
}

export function acknowledgeIncident(id: string, actor: string): Promise<Incident> {
  return action(id, "acknowledge", { actor });
}

export function investigateIncident(id: string, actor: string): Promise<Incident> {
  return action(id, "investigate", { actor });
}

export function assignIncident(id: string, actor: string, assignee: string): Promise<Incident> {
  return action(id, "assign", { actor, assignee });
}

export function addIncidentComment(id: string, author: string, message: string): Promise<Incident> {
  return action(id, "comments", { author, message });
}

export function resolveIncident(id: string, actor: string, note: string): Promise<Incident> {
  return action(id, "resolve", { actor, note });
}

export function reopenIncident(id: string, actor: string, note: string): Promise<Incident> {
  return action(id, "reopen", { actor, note });
}

function action(id: string, path: string, body: Record<string, string>): Promise<Incident> {
  return apiFetch<Incident>(`/api/v1/incidents/${id}/${path}`, {
    method: "POST",
    body: JSON.stringify(body),
  });
}
