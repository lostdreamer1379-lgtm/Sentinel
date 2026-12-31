import { useState } from "react";
import { PlayCircle, Plus } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import { Button } from "@/components/ui/Button";
import { Modal } from "@/components/ui/Modal";
import { SimulationCard } from "@/components/simulator/SimulationCard";
import { CreateSimulationForm } from "@/components/simulator/CreateSimulationForm";
import { useSimulations } from "@/hooks/useSimulations";
import { useDevices } from "@/hooks/useDevices";

export function SimulatorPage() {
  const { data: simulations, isLoading: simulationsLoading, isError: simulationsError } = useSimulations();
  const { data: devices, isLoading: devicesLoading } = useDevices();
  const [createOpen, setCreateOpen] = useState(false);

  const isLoading = simulationsLoading || devicesLoading;
  const deviceById = new Map((devices ?? []).map((d) => [d.id, d]));

  return (
    <AppShell title="Simulator" subtitle="Create and run virtual device simulations">
      <Card>
        <CardHeader
          title="Simulations"
          subtitle={simulations ? `${simulations.length} simulation${simulations.length === 1 ? "" : "s"}` : undefined}
          action={
            <Button onClick={() => setCreateOpen(true)}>
              <Plus size={16} /> New Simulation
            </Button>
          }
        />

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
    </AppShell>
  );
}
