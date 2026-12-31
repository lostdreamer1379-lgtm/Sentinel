import { apiFetch } from "@/lib/api";

export interface HealthFactorDto {
  name: string;
  points: number;
  maxPoints: number;
  explanation: string;
}

export interface DeviceHealthDto {
  deviceId: string;
  score: number;
  factors: HealthFactorDto[];
}

export interface FleetSummaryDto {
  totalActiveDevices: number;
  onlineCount: number;
  offlineCount: number;
  pendingCount: number;
  averageHealthScore: number;
}

export function fetchDeviceHealth(deviceId: string): Promise<DeviceHealthDto> {
  return apiFetch<DeviceHealthDto>(`/api/v1/devices/${deviceId}/health`);
}

export function fetchFleetSummary(): Promise<FleetSummaryDto> {
  return apiFetch<FleetSummaryDto>("/api/v1/fleet/summary");
}
