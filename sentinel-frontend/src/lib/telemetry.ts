import { apiFetch } from "@/lib/api";

export interface TelemetryEventDto {
  id: string;
  deviceId: string;
  sensorId: string;
  value: number;
  unit: string | null;
  eventTimestamp: string;
  receivedAt: string;
  sequenceNumber: number | null;
  source: "SIMULATOR" | "DEVICE";
}

export interface TelemetryPageDto {
  events: TelemetryEventDto[];
  totalCount: number;
  totalPages: number;
  page: number;
  pageSize: number;
}

export function fetchTelemetry(deviceId: string | undefined, page: number, pageSize: number): Promise<TelemetryPageDto> {
  const base = deviceId ? `/api/v1/devices/${deviceId}/telemetry` : "/api/v1/telemetry";
  return apiFetch<TelemetryPageDto>(`${base}?page=${page}&pageSize=${pageSize}`);
}

export function clearAllTelemetry(): Promise<void> {
  return apiFetch<void>("/api/v1/telemetry", { method: "DELETE" });
}
