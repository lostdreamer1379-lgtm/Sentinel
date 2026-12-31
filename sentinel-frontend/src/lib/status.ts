import { apiFetch } from "@/lib/api";
import type { PlatformStatus } from "@/types/status";

export function fetchPlatformStatus(): Promise<PlatformStatus> {
  return apiFetch<PlatformStatus>("/api/v1/status");
}
