import { apiFetch } from "@/lib/api";
import type { ProcessingMetrics } from "@/types/command";

export async function fetchProcessingMetrics(): Promise<ProcessingMetrics> {
  return apiFetch<ProcessingMetrics>("/api/v1/operations/processing-metrics");
}
