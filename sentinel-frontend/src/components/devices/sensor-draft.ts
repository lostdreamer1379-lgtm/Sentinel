import type { MetricType, SensorDataType } from "@/types/device";

/**
 * A sensor configured in the registration form before the device (and
 * therefore the sensor) has a real ID. Submitted as part of the device's
 * sensor list via POST /api/v1/devices/{id}/sensors calls made right after
 * the device itself is created — the backend's addSensor endpoint is the
 * only way sensors get attached, so the frontend makes N+1 calls (1 to
 * create the device, N to attach each configured sensor) rather than a
 * single combined endpoint, matching the REST contract defined in Phase 1.
 */
export interface SensorDraft {
  draftId: string;
  name: string;
  metricType: MetricType;
  unit: string;
  dataType: SensorDataType;
  minimumValue: string;
  maximumValue: string;
  warningThreshold: string;
  criticalThreshold: string;
}

export function createEmptySensorDraft(): SensorDraft {
  return {
    draftId: crypto.randomUUID(),
    name: "",
    metricType: "TEMPERATURE",
    unit: "°C",
    dataType: "NUMERIC",
    minimumValue: "",
    maximumValue: "",
    warningThreshold: "",
    criticalThreshold: "",
  };
}

export function parseOptionalNumber(value: string): number | null {
  if (value.trim() === "") return null;
  const parsed = Number(value);
  return Number.isNaN(parsed) ? null : parsed;
}

export const METRIC_TYPE_DEFAULT_UNITS: Record<MetricType, string> = {
  TEMPERATURE: "°C",
  HUMIDITY: "%",
  PRESSURE: "hPa",
  VOLTAGE: "V",
  CURRENT: "A",
  POWER: "W",
  BATTERY_PERCENTAGE: "%",
  VIBRATION: "mm/s",
  CO2: "ppm",
  CUSTOM: "",
};

export const METRIC_TYPE_OPTIONS: { value: MetricType; label: string }[] = [
  { value: "TEMPERATURE", label: "Temperature" },
  { value: "HUMIDITY", label: "Humidity" },
  { value: "PRESSURE", label: "Pressure" },
  { value: "VOLTAGE", label: "Voltage" },
  { value: "CURRENT", label: "Current" },
  { value: "POWER", label: "Power" },
  { value: "BATTERY_PERCENTAGE", label: "Battery Percentage" },
  { value: "VIBRATION", label: "Vibration" },
  { value: "CO2", label: "CO2" },
  { value: "CUSTOM", label: "Custom" },
];

export const DEVICE_TYPE_OPTIONS = [
  { value: "GATEWAY", label: "Gateway" },
  { value: "SENSOR_NODE", label: "Sensor Node" },
  { value: "CAMERA", label: "Camera" },
  { value: "CONTROLLER", label: "Controller" },
  { value: "WEARABLE", label: "Wearable" },
  { value: "VEHICLE_TRACKER", label: "Vehicle Tracker" },
  { value: "ENVIRONMENTAL_STATION", label: "Environmental Station" },
  { value: "OTHER", label: "Other" },
] as const;
