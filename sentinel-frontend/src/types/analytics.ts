export type AnalyticsWindow = "24h" | "7d" | "30d";

export interface AnalyticsSummary {
  window: AnalyticsWindow;
  from: string;
  to: string;
  fleet: {
    totalDevices: number;
    online: number;
    offline: number;
    pending: number;
    averageHealthScore: number;
    uptime: Array<{ deviceId: string; name: string; uptimePercent: number }>;
  };
  telemetry: {
    totalEvents: number;
    volume: Array<{ at: string; count: number }>;
  };
  incidents: {
    total: number;
    critical: number;
    warning: number;
    reopened?: number;
    frequency: Array<{ at: string; count: number }>;
    reopenedFrequency?: Array<{ at: string; count: number }>;
  };
  sensorTrends: Array<{
    sensorId: string;
    sensorName: string;
    unit: string | null;
    at: string;
    average: number;
    minimum: number;
    maximum: number;
    count: number;
  }>;
  healthTrend: Array<{ at: string; averageScore: number }>;
  problematicDevices: Array<{
    deviceId: string;
    name: string;
    activeAnomalies: number;
    unresolvedIncidents: number;
  }>;
  recentAnomalies: Array<{
    id: string;
    deviceName: string;
    rule: string;
    severity: "WARNING" | "CRITICAL";
    detectedAt: string;
    explanation: string;
    active: boolean;
  }>;
  historicalAnomalies: number;
  processing: {
    submitted: number;
    processed: number;
    duplicate: number;
    rejected: number;
    backpressureRejected: number;
    queueDepth: number;
    queueCapacity: number;
    workerCount: number;
    averageLatencyMillis: number;
    p95LatencyMillis: number;
    p99LatencyMillis: number;
  };
}
