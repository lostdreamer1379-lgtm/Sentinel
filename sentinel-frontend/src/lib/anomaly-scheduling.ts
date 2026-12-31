import { apiFetch } from "@/lib/api";
import type {
  AnomalySchedulingAlgorithm,
  AnomalySchedulingMode,
  AnomalySchedulingSnapshot,
} from "@/types/anomaly-scheduling";

export const ANOMALY_SCHEDULING_ALGORITHM_LABELS: Record<AnomalySchedulingAlgorithm, string> = {
  FIFO: "First in, first out",
  SEVERITY_AGING: "Severity priority with aging",
  DEVICE_ROUND_ROBIN: "Per-device round-robin",
};

export const ANOMALY_SCHEDULING_ALGORITHM_DESCRIPTIONS: Record<AnomalySchedulingAlgorithm, string> = {
  FIFO: "Processes anomalies in arrival order for predictable, simple dispatch.",
  SEVERITY_AGING: "Critical anomalies start 60 priority points higher; each second of waiting adds one point, preventing warning starvation.",
  DEVICE_ROUND_ROBIN: "Alternates between devices when possible so one noisy device cannot monopolize dispatch.",
};

export function fetchAnomalyScheduling(): Promise<AnomalySchedulingSnapshot> {
  return apiFetch<AnomalySchedulingSnapshot>("/api/v1/anomaly-scheduling");
}

export function updateAnomalyScheduling(
  mode: AnomalySchedulingMode,
  algorithm: AnomalySchedulingAlgorithm,
): Promise<AnomalySchedulingSnapshot> {
  return apiFetch<AnomalySchedulingSnapshot>("/api/v1/anomaly-scheduling", {
    method: "PUT",
    body: JSON.stringify({ mode, algorithm }),
  });
}
