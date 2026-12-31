import { apiFetch } from "@/lib/api";
import type {
  AnomalySchedulingAlgorithm,
  AnomalySchedulingMode,
  AnomalySchedulingSnapshot,
} from "@/types/anomaly-scheduling";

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
