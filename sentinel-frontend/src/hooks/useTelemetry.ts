import { useQuery } from "@tanstack/react-query";
import { fetchTelemetry } from "@/lib/telemetry";

export function useTelemetry(deviceId: string | undefined, page: number, pageSize = 25) {
  return useQuery({
    queryKey: ["telemetry", deviceId ?? "all", page, pageSize],
    queryFn: () => fetchTelemetry(deviceId, page, pageSize),
    refetchInterval: 3000,
  });
}
