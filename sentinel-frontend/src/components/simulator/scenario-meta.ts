import type { ScenarioType } from "@/types/device";

export const SCENARIO_OPTIONS: { value: ScenarioType; label: string; description: string }[] = [
  { value: "NORMAL_OPERATION", label: "Normal Operation", description: "Stable readings with small realistic variation" },
  { value: "TEMPERATURE_SPIKE", label: "Temperature Spike", description: "Gradually ramps past warning and critical thresholds" },
  { value: "BATTERY_DRAIN", label: "Battery Drain", description: "Gradually decreases toward the sensor's minimum" },
  { value: "DEVICE_DISCONNECTION", label: "Device Disconnection", description: "Stops generating readings after a short warm-up" },
  { value: "VOLTAGE_INSTABILITY", label: "Voltage Instability", description: "Large, erratic fluctuations each tick" },
  { value: "SENSOR_MALFUNCTION", label: "Sensor Malfunction", description: "Invalid, implausible, or missing readings" },
  { value: "HIGH_FREQUENCY_TELEMETRY", label: "High-Frequency Telemetry", description: "Normal readings generated rapidly (pair with a short interval)" },
  { value: "RECOVERY", label: "Recovery", description: "Ramps back toward normal from an abnormal state" },
];

export function scenarioLabel(type: ScenarioType): string {
  return SCENARIO_OPTIONS.find((o) => o.value === type)?.label ?? type;
}
