import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { clearAllTelemetry, fetchTelemetry } from "@/lib/telemetry";

export function useTelemetry(deviceId: string | undefined, page: number, pageSize = 25) {
  return useQuery({
    queryKey: ["telemetry", deviceId ?? "all", page, pageSize],
    queryFn: () => fetchTelemetry(deviceId, page, pageSize),
    refetchInterval: 3000,
  });
}

export function useClearAllTelemetry() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: clearAllTelemetry,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["telemetry"] });
      void queryClient.invalidateQueries({ queryKey: ["analytics"] });
      void queryClient.invalidateQueries({ queryKey: ["fleet-summary"] });
      void queryClient.invalidateQueries({ queryKey: ["device-health"] });
    },
  });
}
