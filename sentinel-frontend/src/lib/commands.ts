import { apiFetch } from "@/lib/api";
import type { DeviceCommand, DeviceCommandType } from "@/types/command";

export async function fetchDeviceCommands(deviceId: string): Promise<DeviceCommand[]> {
  return apiFetch<DeviceCommand[]>(`/api/v1/devices/${deviceId}/commands`);
}

export async function submitDeviceCommand(
  deviceId: string,
  commandType: DeviceCommandType,
  parameters: Record<string, string>,
): Promise<DeviceCommand> {
  return apiFetch<DeviceCommand>(`/api/v1/devices/${deviceId}/commands`, {
    method: "POST",
    body: JSON.stringify({ commandType, parameters }),
  });
}
