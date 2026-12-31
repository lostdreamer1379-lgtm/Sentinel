export type DeviceCommandType =
  | "REQUEST_STATUS"
  | "CHANGE_REPORTING_INTERVAL"
  | "RESTART_DEVICE"
  | "ENABLE_SENSOR"
  | "DISABLE_SENSOR"
  | "REQUEST_DIAGNOSTICS"
  | "CHANGE_SIMULATION_SCENARIO";

export type DeviceCommandStatus = "ACCEPTED" | "EXECUTED" | "FAILED" | "TIMED_OUT";

export interface DeviceCommand {
  id: string;
  deviceId: string;
  commandType: DeviceCommandType;
  parameters: Record<string, string>;
  createdAt: string;
  status: DeviceCommandStatus;
  acceptedAt: string | null;
  completedAt: string | null;
  response: string | null;
  failureReason: string | null;
}

export interface ProcessingMetrics {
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
}
