import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { clearAnomalyHistory, fetchAnalytics } from "@/lib/analytics";
import type { AnalyticsWindow } from "@/types/analytics";

export function useAnalytics(window: AnalyticsWindow, anomalyPage: number) {
  return useQuery({
    queryKey: ["analytics", window, anomalyPage],
    queryFn: () => fetchAnalytics(window, anomalyPage),
    refetchInterval: 15_000,
    refetchOnWindowFocus: true,
  });
}

export function useClearAnomalyHistory() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: clearAnomalyHistory,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["analytics"] });
      void queryClient.invalidateQueries({ queryKey: ["anomalies"] });
      void queryClient.invalidateQueries({ queryKey: ["incidents"] });
    },
  });
}
