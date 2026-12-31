import { useQuery } from "@tanstack/react-query";
import { fetchPlatformStatus } from "@/lib/status";

/**
 * Polls the backend's /api/v1/status endpoint. This is the one piece of
 * genuinely live data Phase 1 has available, and it drives the header's
 * connection indicator — a real "is the backend reachable" signal rather
 * than a hardcoded green dot.
 */
export function usePlatformStatus() {
  return useQuery({
    queryKey: ["platform-status"],
    queryFn: fetchPlatformStatus,
    retry: 1,
    refetchInterval: 15_000,
  });
}
