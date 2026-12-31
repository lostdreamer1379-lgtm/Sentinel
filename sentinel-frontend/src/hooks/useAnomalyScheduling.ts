import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { fetchAnomalyScheduling, updateAnomalyScheduling } from "@/lib/anomaly-scheduling";
import type { AnomalySchedulingAlgorithm, AnomalySchedulingMode } from "@/types/anomaly-scheduling";

const SCHEDULING_KEY = ["anomaly-scheduling"] as const;

export function useAnomalyScheduling(enabled = true) {
  return useQuery({
    queryKey: SCHEDULING_KEY,
    queryFn: fetchAnomalyScheduling,
    enabled,
    refetchInterval: 2000,
  });
}

export function useUpdateAnomalyScheduling() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ mode, algorithm }: { mode: AnomalySchedulingMode; algorithm: AnomalySchedulingAlgorithm }) =>
      updateAnomalyScheduling(mode, algorithm),
    onSuccess: (snapshot) => queryClient.setQueryData(SCHEDULING_KEY, snapshot),
  });
}
