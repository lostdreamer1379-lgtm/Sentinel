import { useState } from "react";
import { PlayCircle, Plus, Trash2 } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { Button } from "@/components/ui/Button";
import { Modal } from "@/components/ui/Modal";
import { SimulationCard } from "@/components/simulator/SimulationCard";
import { CreateSimulationForm } from "@/components/simulator/CreateSimulationForm";
import { useClearPastSimulations, useSimulations } from "@/hooks/useSimulations";
import { useDevices } from "@/hooks/useDevices";
import { useProcessingMetrics } from "@/hooks/useProcessingMetrics";

export function SimulatorPage() {
  const { data: simulations, isLoading: simulationsLoading, isError: simulationsError } = useSimulations();
  const { data: devices, isLoading: devicesLoading } = useDevices();
  const { data: processingMetrics } = useProcessingMetrics();
  const [createOpen, setCreateOpen] = useState(false);
  const [clearOpen, setClearOpen] = useState(false);
  const clearPast = useClearPastSimulations();

  const isLoading = simulationsLoading || devicesLoading;
  const deviceById = new Map((devices ?? []).map((d) => [d.id, d]));
  const pastCount = (simulations ?? []).filter((sim) => sim.status !== "RUNNING" && sim.status !== "PAUSED").length;

  return (
    <AppShell title="Simulator" subtitle="Create and run virtual device simulations">
      <Card>
        <CardHeader
          title="Simulations"
          subtitle={simulations ? `${simulations.length} simulation${simulations.length === 1 ? "" : "s"}` : undefined}
          action={<div className="flex flex-wrap justify-end gap-2">
            <Button variant="danger" disabled={pastCount === 0} onClick={() => setClearOpen(true)} className="px-3 py-1.5 text-xs">
              <Trash2 size={14} /> Clear past
            </Button>
            <Button onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> New Simulation
            </Button>
          </div>}
        />

        {clearPast.isError && <p role="alert" className="mb-3 rounded-lg border border-critical/30 bg-critical/10 px-3 py-2 text-xs text-critical">{clearPast.error.message}</p>}

        {isLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading...</p>}

        {simulationsError && (
          <EmptyState
            icon={PlayCircle}
            title="Could not load simulations"
            description="The backend may not be running, or PostgreSQL may not be reachable. See LOCAL_SETUP_GUIDE.md."
          />
        )}

        {simulations && simulations.length === 0 && (
          <EmptyState
            icon={PlayCircle}
            title="No simulations yet"
            description="Create a simulation for one of your registered devices to start generating telemetry."
            action={<Button onClick={() => setCreateOpen(true)}>Create your first simulation</Button>}
          />
        )}
      </Card>

      {processingMetrics && (
        <div className="mt-4">
          <Card>
            <CardHeader title="Processing performance" subtitle="Telemetry ingestion queue for live and historical measurements" />
            <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
              <div className="rounded-lg border border-border p-3">
                <p className="text-[11px] uppercase text-text-secondary">Queue depth</p>
                <p className="mt-1 text-lg font-semibold text-text-primary">{processingMetrics.queueDepth}/{processingMetrics.queueCapacity}</p>
              </div>
              <div className="rounded-lg border border-border p-3">
                <p className="text-[11px] uppercase text-text-secondary">Workers</p>
                <p className="mt-1 text-lg font-semibold text-text-primary">{processingMetrics.workerCount}</p>
              </div>
              <div className="rounded-lg border border-border p-3">
                <p className="text-[11px] uppercase text-text-secondary">Average latency</p>
                <p className="mt-1 text-lg font-semibold text-text-primary">{processingMetrics.averageLatencyMillis} ms</p>
              </div>
              <div className="rounded-lg border border-border p-3">
                <p className="text-[11px] uppercase text-text-secondary">Rejected / duplicate</p>
                <p className="mt-1 text-lg font-semibold text-text-primary">{processingMetrics.rejected} / {processingMetrics.duplicate}</p>
              </div>
            </div>
          </Card>
        </div>
      )}

      {simulations && simulations.length > 0 && (
        <div className="mt-4 space-y-3">
          {simulations.map((sim) => (
            <SimulationCard key={sim.id} simulation={sim} device={deviceById.get(sim.deviceId)} />
          ))}
        </div>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create New Simulation">
        <CreateSimulationForm
          devices={devices ?? []}
          onSuccess={() => setCreateOpen(false)}
          onCancel={() => setCreateOpen(false)}
        />
      </Modal>
      <Modal open={clearOpen} onClose={() => setClearOpen(false)} title="Clear past simulations?">
        <p className="text-sm leading-6 text-text-secondary">
          This removes {pastCount} inactive simulation record{pastCount === 1 ? "" : "s"}. Running and paused simulations are kept. Telemetry generated by removed simulation runs is deleted and Analytics refreshes automatically.
        </p>
        <div className="mt-5 flex justify-end gap-2">
          <Button variant="secondary" onClick={() => setClearOpen(false)}>Cancel</Button>
          <Button variant="danger" loading={clearPast.isPending} onClick={() => clearPast.mutate(undefined, {
            onSuccess: () => setClearOpen(false),
          })}>Clear past simulations</Button>
        </div>
      </Modal>
    </AppShell>
  );
}
