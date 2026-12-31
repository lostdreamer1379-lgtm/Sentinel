import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as simulationsApi from "@/lib/simulations";
import type { CreateSimulationPayload, ScenarioType } from "@/types/device";

const SIMULATIONS_KEY = ["simulations"] as const;

/**
 * Polls every 2 seconds while any simulation might be actively running, so
 * the operator sees live generated/processed/failed counters without a
 * manual refresh. React Query's refetchInterval re-evaluates on every
 * successful fetch, so this naturally keeps polling as long as the list
 * is mounted - it does not try to detect "is anything actually RUNNING"
 * client-side, since that would just be inferring state the server already
 * knows authoritatively.
 */
export function useSimulations(deviceId?: string) {
  return useQuery({
    queryKey: deviceId ? [...SIMULATIONS_KEY, deviceId] : SIMULATIONS_KEY,
    queryFn: () => simulationsApi.fetchSimulations(deviceId),
    refetchInterval: 2000,
  });
}

export function useCreateSimulation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateSimulationPayload) => simulationsApi.createSimulation(payload),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SIMULATIONS_KEY }),
  });
}

export function useSimulationActions(simulationId: string) {
  const queryClient = useQueryClient();
  const invalidate = () => queryClient.invalidateQueries({ queryKey: SIMULATIONS_KEY });
  const invalidateStoppedData = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: SIMULATIONS_KEY }),
      queryClient.invalidateQueries({ queryKey: ["telemetry"] }),
      queryClient.invalidateQueries({ queryKey: ["analytics"] }),
      queryClient.invalidateQueries({ queryKey: ["incidents"] }),
      queryClient.invalidateQueries({ queryKey: ["anomalies"] }),
      queryClient.invalidateQueries({ queryKey: ["fleet-summary"] }),
      queryClient.invalidateQueries({ queryKey: ["device-health"] }),
    ]);
  };

  const start = useMutation({ mutationFn: () => simulationsApi.startSimulation(simulationId), onSuccess: invalidate });
  const pause = useMutation({ mutationFn: () => simulationsApi.pauseSimulation(simulationId), onSuccess: invalidate });
  const resume = useMutation({ mutationFn: () => simulationsApi.resumeSimulation(simulationId), onSuccess: invalidate });
  const stop = useMutation({ mutationFn: () => simulationsApi.stopSimulation(simulationId), onSuccess: invalidateStoppedData });
  const changeScenario = useMutation({
    mutationFn: (scenarioType: ScenarioType) => simulationsApi.changeSimulationScenario(simulationId, scenarioType),
    onSuccess: invalidate,
  });

  return { start, pause, resume, stop, changeScenario };
}

export function useClearPastSimulations() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: simulationsApi.clearPastSimulations,
    onSuccess: () => {
      // Let the DELETE finish the mutation immediately so the confirmation
      // dialog closes. Background refetches can be slow (especially Analytics
      // after deleting many telemetry rows) and must not keep the button stuck
      // in its pending state.
      void queryClient.invalidateQueries({ queryKey: SIMULATIONS_KEY });
      void queryClient.invalidateQueries({ queryKey: ["telemetry"] });
      void queryClient.invalidateQueries({ queryKey: ["analytics"] });
    },
  });
}
