import { apiFetch } from "@/lib/api";
import type { Device, DeviceRegistrationPayload, SensorRegistrationPayload } from "@/types/device";

export function fetchDevices(): Promise<Device[]> {
  return apiFetch<Device[]>("/api/v1/devices");
}

export function fetchDevice(id: string): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${id}`);
}

export function registerDevice(payload: DeviceRegistrationPayload): Promise<Device> {
  return apiFetch<Device>("/api/v1/devices", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function renameDevice(id: string, name: string): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${id}/name`, {
    method: "PATCH",
    body: JSON.stringify({ name }),
  });
}

export function updateDevice(id: string, description: string | null, location: string | null): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${id}`, {
    method: "PUT",
    body: JSON.stringify({ description, location }),
  });
}

export function enableDevice(id: string): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${id}/enable`, { method: "POST" });
}

export function disableDevice(id: string): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${id}/disable`, { method: "POST" });
}

export function archiveDevice(id: string): Promise<void> {
  return apiFetch<void>(`/api/v1/devices/${id}`, { method: "DELETE" });
}

export function addSensor(deviceId: string, payload: SensorRegistrationPayload): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${deviceId}/sensors`, {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function removeSensor(deviceId: string, sensorId: string): Promise<Device> {
  return apiFetch<Device>(`/api/v1/devices/${deviceId}/sensors/${sensorId}`, { method: "DELETE" });
}
