import { useQuery } from "@tanstack/react-query";
import { fetchProcessingMetrics } from "@/lib/operations";

export function useProcessingMetrics() {
  return useQuery({
    queryKey: ["processing-metrics"],
    queryFn: fetchProcessingMetrics,
    refetchInterval: 3000,
  });
}
