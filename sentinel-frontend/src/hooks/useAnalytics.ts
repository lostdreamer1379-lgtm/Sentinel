import { useQuery } from "@tanstack/react-query";
import { fetchAnalytics } from "@/lib/analytics";
import type { AnalyticsWindow } from "@/types/analytics";

export function useAnalytics(window: AnalyticsWindow) {
  return useQuery({
    queryKey: ["analytics", window],
    queryFn: () => fetchAnalytics(window),
    refetchInterval: 60_000,
  });
}
