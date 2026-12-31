import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import * as incidentsApi from "@/lib/incidents";
import type { AnomalyFilters, IncidentFilters } from "@/lib/incidents";
import type { AnomalyRuleSetting } from "@/types/incident";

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

export function useAnomalies(filters: AnomalyFilters = {}, enabled = true, refetchInterval = 15_000) {
  return useQuery({
    queryKey: ["anomalies", filters],
    queryFn: () => incidentsApi.fetchAnomalies(filters),
    refetchInterval,
    refetchIntervalInBackground: false,
    enabled,
  });
}

export function useAnomalyRules(enabled = true) {
  return useQuery({
    queryKey: ["anomaly-rules"],
    queryFn: incidentsApi.fetchAnomalyRules,
    enabled,
    refetchInterval: 2000,
  });
}

export function useUpdateAnomalyRule() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ rule, enabled }: { rule: AnomalyRuleSetting["rule"]; enabled: boolean }) =>
      incidentsApi.updateAnomalyRule(rule, enabled),
    onSuccess: async (updatedRule) => {
      queryClient.setQueryData<AnomalyRuleSetting[]>(["anomaly-rules"], (current) =>
        current?.map((rule) => rule.rule === updatedRule.rule ? updatedRule : rule));
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["anomalies"] }),
        queryClient.invalidateQueries({ queryKey: ["incidents"] }),
      ]);
    },
  });
}

export function useIncidentActions(id: string) {
  const queryClient = useQueryClient();
  const invalidate = () => {
    void queryClient.invalidateQueries({ queryKey: ["incidents"] });
    void queryClient.invalidateQueries({ queryKey: ["incident", id] });
    void queryClient.invalidateQueries({ queryKey: ["anomalies"] });
    void queryClient.invalidateQueries({ queryKey: ["telemetry"] });
    void queryClient.invalidateQueries({ queryKey: ["analytics"] });
    void queryClient.invalidateQueries({ queryKey: ["fleet-summary"] });
    void queryClient.invalidateQueries({ queryKey: ["device-health"] });
  };
  const acknowledge = useMutation({
    mutationFn: () => incidentsApi.acknowledgeIncident(id),
    onSuccess: invalidate,
  });
  const investigate = useMutation({
    mutationFn: () => incidentsApi.investigateIncident(id),
    onSuccess: invalidate,
  });
  const assign = useMutation({
    mutationFn: ({ assignee }: { assignee: string }) =>
      incidentsApi.assignIncident(id, assignee),
    onSuccess: invalidate,
  });
  const comment = useMutation({
    mutationFn: ({ message }: { message: string }) =>
      incidentsApi.addIncidentComment(id, message),
    onSuccess: invalidate,
  });
  const resolve = useMutation({
    mutationFn: ({ note }: { note: string }) =>
      incidentsApi.resolveIncident(id, note),
    onSuccess: invalidate,
  });
  const reopen = useMutation({
    mutationFn: ({ note }: { note: string }) =>
      incidentsApi.reopenIncident(id, note),
    onSuccess: invalidate,
  });

  return { acknowledge, investigate, assign, comment, resolve, reopen };
}

export function useClearAllIncidents() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: incidentsApi.clearAllIncidents,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ["incidents"] });
      void queryClient.invalidateQueries({ queryKey: ["incident"] });
      void queryClient.invalidateQueries({ queryKey: ["analytics"] });
      void queryClient.invalidateQueries({ queryKey: ["fleet-summary"] });
      void queryClient.invalidateQueries({ queryKey: ["device-health"] });
    },
  });
}
