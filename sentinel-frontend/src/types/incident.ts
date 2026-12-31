export type AnomalySeverity = "WARNING" | "CRITICAL";
export type IncidentSeverity = "WARNING" | "CRITICAL";
export type IncidentStatus = "OPEN" | "ACKNOWLEDGED" | "INVESTIGATING" | "RESOLVED" | "REOPENED";

export type AnomalyRule =
  | "THRESHOLD_VIOLATION"
  | "SPIKE"
  | "SUSTAINED_VIOLATION"
  | "MISSING_HEARTBEAT"
  | "STALE_TELEMETRY"
  | "SENSOR_MALFUNCTION"
  | "BATTERY_DEPLETION";

export interface Anomaly {
  id: string;
  correlationKey: string;
  deviceId: string;
  sensorId: string | null;
  rule: AnomalyRule;
  severity: AnomalySeverity;
  observedValue: number | null;
  expectedRange: string | null;
  firstDetectedAt: string;
  lastDetectedAt: string;
  explanation: string;
  occurrenceCount: number;
  eventIds: string[];
  active: boolean;
  resolvedAt: string | null;
}

export interface IncidentComment {
  id: string;
  author: string;
  message: string;
  createdAt: string;
}

export interface IncidentHistoryEntry {
  id: string;
  action: string;
  actor: string;
  note: string | null;
  occurredAt: string;
}

export interface Incident {
  id: string;
  correlationKey: string;
  title: string;
  description: string;
  severity: IncidentSeverity;
  status: IncidentStatus;
  deviceId: string;
  sensorId: string | null;
  detectionSource: string;
  assignee: string | null;
  createdAt: string;
  updatedAt: string;
  resolvedAt: string | null;
  anomalyIds: string[];
  eventIds: string[];
  comments: IncidentComment[];
  history: IncidentHistoryEntry[];
}

export interface AnomalyRuleSetting {
  rule: AnomalyRule;
  enabled: boolean;
  parameters: Record<string, string>;
}
