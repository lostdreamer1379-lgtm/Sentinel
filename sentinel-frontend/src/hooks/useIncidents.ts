import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as incidentsApi from "@/lib/incidents";
import type { AnomalyFilters, IncidentFilters } from "@/lib/incidents";

export function useIncidents(filters: IncidentFilters = {}, enabled = true) {
  return useQuery({
    queryKey: ["incidents", filters],
    queryFn: () => incidentsApi.fetchIncidents(filters),
    refetchInterval: 5000,
    enabled,
  });
}

export function useIncident(id: string | undefined, enabled = true) {
  return useQuery({
    queryKey: ["incident", id],
    queryFn: () => {
      if (!id) throw new Error("Incident ID is required.");
      return incidentsApi.fetchIncident(id);
    },
    enabled: Boolean(id) && enabled,
    refetchInterval: 5000,
  });
}

export function useAnomalies(filters: AnomalyFilters = {}, enabled = true) {
  return useQuery({
    queryKey: ["anomalies", filters],
    queryFn: () => incidentsApi.fetchAnomalies(filters),
    refetchInterval: 5000,
    enabled,
  });
}

export function useAnomalyRules(enabled = true) {
  return useQuery({
    queryKey: ["anomaly-rules"],
    queryFn: incidentsApi.fetchAnomalyRules,
    enabled,
  });
}

export function useIncidentActions(id: string) {
  const queryClient = useQueryClient();
  const invalidate = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["incidents"] }),
      queryClient.invalidateQueries({ queryKey: ["incident", id] }),
      queryClient.invalidateQueries({ queryKey: ["anomalies"] }),
      queryClient.invalidateQueries({ queryKey: ["fleet-summary"] }),
      queryClient.invalidateQueries({ queryKey: ["device-health"] }),
    ]);
  };
  const acknowledge = useMutation({
    mutationFn: (actor: string) => incidentsApi.acknowledgeIncident(id, actor),
    onSuccess: invalidate,
  });
  const investigate = useMutation({
    mutationFn: (actor: string) => incidentsApi.investigateIncident(id, actor),
    onSuccess: invalidate,
  });
  const assign = useMutation({
    mutationFn: ({ actor, assignee }: { actor: string; assignee: string }) =>
      incidentsApi.assignIncident(id, actor, assignee),
    onSuccess: invalidate,
  });
  const comment = useMutation({
    mutationFn: ({ author, message }: { author: string; message: string }) =>
      incidentsApi.addIncidentComment(id, author, message),
    onSuccess: invalidate,
  });
  const resolve = useMutation({
    mutationFn: ({ actor, note }: { actor: string; note: string }) =>
      incidentsApi.resolveIncident(id, actor, note),
    onSuccess: invalidate,
  });
  const reopen = useMutation({
    mutationFn: ({ actor, note }: { actor: string; note: string }) =>
      incidentsApi.reopenIncident(id, actor, note),
    onSuccess: invalidate,
  });

  return { acknowledge, investigate, assign, comment, resolve, reopen };
}
