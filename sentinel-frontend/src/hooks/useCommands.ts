import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { fetchDeviceCommands, submitDeviceCommand } from "@/lib/commands";
import type { DeviceCommandType } from "@/types/command";

export function useDeviceCommands(deviceId: string | undefined) {
  return useQuery({
    queryKey: ["device-commands", deviceId],
    queryFn: () => fetchDeviceCommands(deviceId as string),
    enabled: Boolean(deviceId),
    refetchInterval: 2000,
  });
}

export function useSubmitDeviceCommand(deviceId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ commandType, parameters }: { commandType: DeviceCommandType; parameters: Record<string, string> }) =>
      submitDeviceCommand(deviceId, commandType, parameters),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["device-commands", deviceId] });
    },
  });
}
