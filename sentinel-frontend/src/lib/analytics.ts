import { apiFetch } from "@/lib/api";
import type { AnalyticsSummary, AnalyticsWindow } from "@/types/analytics";

export function fetchAnalytics(window: AnalyticsWindow, anomalyPage: number): Promise<AnalyticsSummary> {
  return apiFetch<AnalyticsSummary>(`/api/v1/analytics?window=${window}&anomalyPage=${anomalyPage}`);
}

export function clearAnomalyHistory(): Promise<void> {
  return apiFetch<void>("/api/v1/anomalies/history", { method: "DELETE" });
}
