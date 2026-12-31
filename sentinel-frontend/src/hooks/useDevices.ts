import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as devicesApi from "@/lib/devices";
import type { DeviceRegistrationPayload, SensorRegistrationPayload } from "@/types/device";

const DEVICES_KEY = ["devices"] as const;

export function useDevices() {
  return useQuery({
    queryKey: DEVICES_KEY,
    queryFn: devicesApi.fetchDevices,
  });
}

export function useDevice(id: string | undefined) {
  return useQuery({
    queryKey: ["devices", id],
    queryFn: () => devicesApi.fetchDevice(id as string),
    enabled: Boolean(id),
  });
}

export function useRegisterDevice() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: DeviceRegistrationPayload) => devicesApi.registerDevice(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: DEVICES_KEY });
    },
  });
}

export function useDeviceLifecycleActions(deviceId: string) {
  const queryClient = useQueryClient();

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: DEVICES_KEY });
    queryClient.invalidateQueries({ queryKey: ["devices", deviceId] });
  };

  const enable = useMutation({
    mutationFn: () => devicesApi.enableDevice(deviceId),
    onSuccess: invalidate,
  });

  const disable = useMutation({
    mutationFn: () => devicesApi.disableDevice(deviceId),
    onSuccess: invalidate,
  });

  const archive = useMutation({
    mutationFn: () => devicesApi.archiveDevice(deviceId),
    onSuccess: invalidate,
  });

  return { enable, disable, archive };
}

export function useAddSensor(deviceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: SensorRegistrationPayload) => devicesApi.addSensor(deviceId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: DEVICES_KEY });
      queryClient.invalidateQueries({ queryKey: ["devices", deviceId] });
    },
  });
}

export function useRemoveSensor(deviceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (sensorId: string) => devicesApi.removeSensor(deviceId, sensorId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: DEVICES_KEY });
      queryClient.invalidateQueries({ queryKey: ["devices", deviceId] });
    },
  });
}
