/**
 * Frontend mirror of the backend domain enums (see sentinel-core's
 * DeviceStatus, DeviceType, MetricType, SensorDataType). Kept here as the
 * single source of truth for the frontend so that device/sensor UI never
 * invents its own ad-hoc string unions.
 */

export type DeviceStatus = "PENDING" | "ONLINE" | "OFFLINE" | "DISABLED" | "ARCHIVED";

export type DeviceType =
  | "GATEWAY"
  | "SENSOR_NODE"
  | "CAMERA"
  | "CONTROLLER"
  | "WEARABLE"
  | "VEHICLE_TRACKER"
  | "ENVIRONMENTAL_STATION"
  | "OTHER";

export type MetricType =
  | "TEMPERATURE"
  | "HUMIDITY"
  | "PRESSURE"
  | "VOLTAGE"
  | "CURRENT"
  | "POWER"
  | "BATTERY_PERCENTAGE"
  | "VIBRATION"
  | "CO2"
  | "CUSTOM";

export type SensorDataType = "NUMERIC" | "INTEGER" | "BOOLEAN";

export interface Sensor {
  id: string;
  deviceId: string;
  name: string;
  metricType: MetricType;
  unit: string | null;
  dataType: SensorDataType;
  minimumValue: number | null;
  maximumValue: number | null;
  warningThreshold: number | null;
  criticalThreshold: number | null;
  enabled: boolean;
}

export interface Device {
  id: string;
  name: string;
  description: string | null;
  deviceType: DeviceType;
  location: string | null;
  tags: string[];
  status: DeviceStatus;
  createdAt: string;
  updatedAt: string;
  lastSeenAt: string | null;
  sensors: Sensor[];
}

/** Matches sentinel-backend's DeviceRegistrationRequest. */
export interface DeviceRegistrationPayload {
  name: string;
  description?: string | null;
  deviceType: DeviceType;
  location?: string | null;
  tags?: string[];
}

/** Matches sentinel-backend's SensorRegistrationRequest. */
export interface SensorRegistrationPayload {
  name: string;
  metricType: MetricType;
  unit?: string | null;
  dataType: SensorDataType;
  minimumValue?: number | null;
  maximumValue?: number | null;
  warningThreshold?: number | null;
  criticalThreshold?: number | null;
}

export type ScenarioType =
  | "NORMAL_OPERATION"
  | "TEMPERATURE_SPIKE"
  | "BATTERY_DRAIN"
  | "DEVICE_DISCONNECTION"
  | "VOLTAGE_INSTABILITY"
  | "SENSOR_MALFUNCTION"
  | "HIGH_FREQUENCY_TELEMETRY"
  | "RECOVERY";

export type SimulationStatus = "CREATED" | "RUNNING" | "PAUSED" | "STOPPED" | "FAILED";

export interface Simulation {
  id: string;
  deviceId: string;
  scenarioType: ScenarioType;
  status: SimulationStatus;
  intervalMillis: number;
  createdAt: string;
  startedAt: string | null;
  stoppedAt: string | null;
  generatedCount: number;
  processedCount: number;
  failedCount: number;
  randomSeed: number | null;
}

export interface CreateSimulationPayload {
  deviceId: string;
  scenarioType: ScenarioType;
  intervalMillis: number;
  randomSeed?: number | null;
}
