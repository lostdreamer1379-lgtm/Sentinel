import { useQuery } from "@tanstack/react-query";
import { fetchDeviceHealth, fetchFleetSummary } from "@/lib/health";

export function useFleetSummary() {
  return useQuery({
    queryKey: ["fleet-summary"],
    queryFn: fetchFleetSummary,
    refetchInterval: 5000,
  });
}

export function useDeviceHealth(deviceId: string | undefined) {
  return useQuery({
    queryKey: ["device-health", deviceId],
    queryFn: () => fetchDeviceHealth(deviceId as string),
    enabled: Boolean(deviceId),
    refetchInterval: 5000,
  });
}
