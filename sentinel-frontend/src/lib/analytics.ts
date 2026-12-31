import { apiFetch } from "@/lib/api";
import type { AnalyticsSummary, AnalyticsWindow } from "@/types/analytics";

export function fetchAnalytics(window: AnalyticsWindow): Promise<AnalyticsSummary> {
  return apiFetch<AnalyticsSummary>(`/api/v1/analytics?window=${window}`);
}
