import { apiFetch } from "@/lib/api";
import type { CreateSimulationPayload, ScenarioType, Simulation } from "@/types/device";

export function fetchSimulations(deviceId?: string): Promise<Simulation[]> {
  const query = deviceId ? `?deviceId=${encodeURIComponent(deviceId)}` : "";
  return apiFetch<Simulation[]>(`/api/v1/simulations${query}`);
}

export function fetchSimulation(id: string): Promise<Simulation> {
  return apiFetch<Simulation>(`/api/v1/simulations/${id}`);
}

export function createSimulation(payload: CreateSimulationPayload): Promise<Simulation> {
  return apiFetch<Simulation>("/api/v1/simulations", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function startSimulation(id: string): Promise<Simulation> {
  return apiFetch<Simulation>(`/api/v1/simulations/${id}/start`, { method: "POST" });
}

export function pauseSimulation(id: string): Promise<Simulation> {
  return apiFetch<Simulation>(`/api/v1/simulations/${id}/pause`, { method: "POST" });
}

export function resumeSimulation(id: string): Promise<Simulation> {
  return apiFetch<Simulation>(`/api/v1/simulations/${id}/resume`, { method: "POST" });
}

export function stopSimulation(id: string): Promise<void> {
  return apiFetch<void>(`/api/v1/simulations/${id}/stop`, { method: "POST" });
}

export function clearPastSimulations(): Promise<void> {
  return apiFetch<void>("/api/v1/simulations/history", { method: "DELETE" });
}

export function changeSimulationScenario(id: string, scenarioType: ScenarioType): Promise<Simulation> {
  return apiFetch<Simulation>(`/api/v1/simulations/${id}/scenario`, {
    method: "POST",
    body: JSON.stringify({ scenarioType }),
  });
}
