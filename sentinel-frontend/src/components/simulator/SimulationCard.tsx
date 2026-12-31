import { Play, Pause, Square, RotateCcw } from "lucide-react";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { SimulationStatusBadge } from "@/components/simulator/SimulationStatusBadge";
import { scenarioLabel } from "@/components/simulator/scenario-meta";
import { useSimulationActions } from "@/hooks/useSimulations";
import type { Device, Simulation } from "@/types/device";

interface SimulationCardProps {
  simulation: Simulation;
  device: Device | undefined;
}

export function SimulationCard({ simulation, device }: SimulationCardProps) {
  const { start, pause, resume, stop } = useSimulationActions(simulation.id);

  const canStart = simulation.status === "CREATED";
  const canPause = simulation.status === "RUNNING";
  const canResume = simulation.status === "PAUSED";
  const canStop = simulation.status === "RUNNING" || simulation.status === "PAUSED";

  return (
    <Card>
      <div className="flex items-start justify-between">
        <div>
          <div className="flex items-center gap-2">
            <h3 className="text-sm font-semibold text-text-primary">{device?.name ?? "Unknown device"}</h3>
            <SimulationStatusBadge status={simulation.status} />
          </div>
          <p className="mt-1 text-xs text-text-secondary">
            {scenarioLabel(simulation.scenarioType)} · every {simulation.intervalMillis}ms
            {simulation.randomSeed !== null && ` · seed ${simulation.randomSeed}`}
          </p>
        </div>

        <div className="flex items-center gap-1.5">
          {canStart && (
            <Button variant="primary" onClick={() => start.mutate()} loading={start.isPending} className="px-3 py-1.5 text-xs">
              <Play size={14} /> Start
            </Button>
          )}
          {canPause && (
            <Button variant="secondary" onClick={() => pause.mutate()} loading={pause.isPending} className="px-3 py-1.5 text-xs">
              <Pause size={14} /> Pause
            </Button>
          )}
          {canResume && (
            <Button variant="primary" onClick={() => resume.mutate()} loading={resume.isPending} className="px-3 py-1.5 text-xs">
              <RotateCcw size={14} /> Resume
            </Button>
          )}
          {canStop && (
            <Button variant="danger" onClick={() => stop.mutate()} loading={stop.isPending} className="px-3 py-1.5 text-xs">
              <Square size={14} /> Stop
            </Button>
          )}
        </div>
      </div>

      <div className="mt-4 grid grid-cols-3 gap-3 border-t border-border pt-3">
        <Counter label="Generated" value={simulation.generatedCount} />
        <Counter label="Processed" value={simulation.processedCount} tone="text-success" />
        <Counter label="Failed" value={simulation.failedCount} tone={simulation.failedCount > 0 ? "text-critical" : undefined} />
      </div>
    </Card>
  );
}

function Counter({ label, value, tone }: { label: string; value: number; tone?: string }) {
  return (
    <div>
      <p className="text-[10px] uppercase tracking-wide text-text-secondary">{label}</p>
      <p className={`mt-0.5 text-lg font-semibold tabular-nums ${tone ?? "text-text-primary"}`}>{value.toLocaleString()}</p>
    </div>
  );
}
