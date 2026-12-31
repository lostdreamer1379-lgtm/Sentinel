import { useState } from "react";
import { Button } from "@/components/ui/Button";
import { FormField, inputClassName } from "@/components/ui/FormField";
import { SCENARIO_OPTIONS } from "@/components/simulator/scenario-meta";
import { useCreateSimulation } from "@/hooks/useSimulations";
import { ApiError } from "@/lib/api";
import type { Device, ScenarioType } from "@/types/device";

interface CreateSimulationFormProps {
  devices: Device[];
  onSuccess: () => void;
  onCancel: () => void;
}

export function CreateSimulationForm({ devices, onSuccess, onCancel }: CreateSimulationFormProps) {
  const eligibleDevices = devices.filter((d) => d.sensors.length > 0 && d.status !== "ARCHIVED");
  const [deviceId, setDeviceId] = useState(eligibleDevices[0]?.id ?? "");
  const [scenarioType, setScenarioType] = useState<ScenarioType>("NORMAL_OPERATION");
  const [intervalMillis, setIntervalMillis] = useState(1000);
  const [useSeed, setUseSeed] = useState(false);
  const [seed, setSeed] = useState("");
  const [error, setError] = useState<string | null>(null);

  const createSimulation = useCreateSimulation();

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError(null);

    if (!deviceId) {
      setError("Select a device to simulate.");
      return;
    }

    try {
      await createSimulation.mutateAsync({
        deviceId,
        scenarioType,
        intervalMillis,
        randomSeed: useSeed && seed.trim() ? Number(seed) : null,
      });
      onSuccess();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to create simulation.");
    }
  }

  if (eligibleDevices.length === 0) {
    return (
      <div className="rounded-lg border border-dashed border-border px-4 py-6 text-center text-xs text-text-secondary">
        No eligible devices. A device needs at least one sensor configured, and must not be archived, before it can be simulated.
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <div className="rounded-lg border border-critical/30 bg-critical/10 px-3 py-2 text-xs text-critical">{error}</div>
      )}

      <FormField label="Device" htmlFor="sim-device" required>
        <select id="sim-device" value={deviceId} onChange={(e) => setDeviceId(e.target.value)} className={inputClassName}>
          {eligibleDevices.map((d) => (
            <option key={d.id} value={d.id}>
              {d.name} ({d.sensors.length} sensor{d.sensors.length === 1 ? "" : "s"})
            </option>
          ))}
        </select>
      </FormField>

      <FormField label="Scenario" htmlFor="sim-scenario" required>
        <select
          id="sim-scenario"
          value={scenarioType}
          onChange={(e) => setScenarioType(e.target.value as ScenarioType)}
          className={inputClassName}
        >
          {SCENARIO_OPTIONS.map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </select>
        <p className="mt-1 text-[11px] text-text-secondary/70">
          {SCENARIO_OPTIONS.find((o) => o.value === scenarioType)?.description}
        </p>
      </FormField>

      <FormField label="Generation interval (ms)" htmlFor="sim-interval" required hint="Minimum 100ms">
        <input
          id="sim-interval"
          type="number"
          min={100}
          value={intervalMillis}
          onChange={(e) => setIntervalMillis(Number(e.target.value))}
          className={inputClassName}
        />
      </FormField>

      <div>
        <label className="flex items-center gap-2 text-xs text-text-secondary">
          <input type="checkbox" checked={useSeed} onChange={(e) => setUseSeed(e.target.checked)} />
          Use a fixed random seed (for reproducible testing)
        </label>
        {useSeed && (
          <input
            type="number"
            value={seed}
            onChange={(e) => setSeed(e.target.value)}
            placeholder="e.g. 42"
            className={inputClassName + " mt-2"}
          />
        )}
      </div>

      <div className="flex justify-end gap-2 border-t border-border pt-4">
        <Button type="button" variant="ghost" onClick={onCancel}>
          Cancel
        </Button>
        <Button type="submit" loading={createSimulation.isPending}>
          Create simulation
        </Button>
      </div>
    </form>
  );
}
