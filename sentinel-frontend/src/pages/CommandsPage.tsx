import { useMemo, useState } from "react";
import { Send, Terminal } from "lucide-react";
import { AppShell } from "@/components/layout/AppShell";
import { Card, CardHeader } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { EmptyState } from "@/components/ui/EmptyState";
import { FormField, inputClassName } from "@/components/ui/FormField";
import { useDevices } from "@/hooks/useDevices";
import { useDeviceCommands, useSubmitDeviceCommand } from "@/hooks/useCommands";
import { useProcessingMetrics } from "@/hooks/useProcessingMetrics";
import type { DeviceCommandStatus, DeviceCommandType } from "@/types/command";

const COMMAND_OPTIONS: Array<{ value: DeviceCommandType; label: string }> = [
  { value: "REQUEST_STATUS", label: "Request status" },
  { value: "CHANGE_REPORTING_INTERVAL", label: "Change reporting interval" },
  { value: "RESTART_DEVICE", label: "Restart device" },
  { value: "ENABLE_SENSOR", label: "Enable sensor" },
  { value: "DISABLE_SENSOR", label: "Disable sensor" },
  { value: "REQUEST_DIAGNOSTICS", label: "Request diagnostics" },
  { value: "CHANGE_SIMULATION_SCENARIO", label: "Change simulation scenario" },
];

export function CommandsPage() {
  const { data: devices } = useDevices();
  const [deviceId, setDeviceId] = useState("");
  const [commandType, setCommandType] = useState<DeviceCommandType>("REQUEST_STATUS");
  const [intervalMillis, setIntervalMillis] = useState("1000");
  const [sensorId, setSensorId] = useState("");
  const [scenarioType, setScenarioType] = useState("NORMAL_OPERATION");

  const selectedDevice = devices?.find((device) => device.id === deviceId);
  const activeDeviceId = deviceId || devices?.[0]?.id || "";
  const commands = useDeviceCommands(activeDeviceId);
  const submit = useSubmitDeviceCommand(activeDeviceId);
  const metrics = useProcessingMetrics();

  const parameters = useMemo<Record<string, string>>(() => {
    const result: Record<string, string> = {};
    if (commandType === "CHANGE_REPORTING_INTERVAL") {
      result.intervalMillis = intervalMillis;
    } else if (commandType === "ENABLE_SENSOR" || commandType === "DISABLE_SENSOR") {
      result.sensorId = sensorId;
    } else if (commandType === "CHANGE_SIMULATION_SCENARIO") {
      result.scenarioType = scenarioType;
    }
    return result;
  }, [commandType, intervalMillis, sensorId, scenarioType]);

  function handleSubmit() {
    if (!activeDeviceId) return;
    submit.mutate({ commandType, parameters });
  }

  return (
    <AppShell title="Commands" subtitle="Simulated device command execution and history">
      <div className="grid grid-cols-1 gap-4 xl:grid-cols-[minmax(320px,0.75fr)_minmax(480px,1.25fr)]">
        <Card>
          <CardHeader title="Execute command" subtitle="Commands are simulated, persisted operations" />
          <FormField label="Device" htmlFor="command-device">
            <DropdownSelect
              id="command-device"
              ariaLabel="Device"
              value={activeDeviceId}
              onValueChange={setDeviceId}
              options={(devices ?? []).map((device) => ({ value: device.id, label: device.name }))}
            />
          </FormField>
          <div className="mt-3">
            <FormField label="Command type" htmlFor="command-type">
              <DropdownSelect
                id="command-type"
                ariaLabel="Command type"
                value={commandType}
                onValueChange={(value) => setCommandType(value as DeviceCommandType)}
                options={COMMAND_OPTIONS}
              />
            </FormField>
          </div>

          {commandType === "CHANGE_REPORTING_INTERVAL" && (
            <div className="mt-3">
              <FormField label="Interval milliseconds" htmlFor="command-interval">
                <input id="command-interval" type="number" min={100} value={intervalMillis}
                  onChange={(event) => setIntervalMillis(event.target.value)} className={inputClassName} />
              </FormField>
            </div>
          )}

          {(commandType === "ENABLE_SENSOR" || commandType === "DISABLE_SENSOR") && (
            <div className="mt-3">
              <FormField label="Sensor" htmlFor="command-sensor">
                <DropdownSelect
                  id="command-sensor"
                  ariaLabel="Sensor"
                  value={sensorId}
                  onValueChange={setSensorId}
                  options={[
                    { value: "", label: "Select sensor" },
                    ...(selectedDevice?.sensors ?? []).map((sensor) => ({ value: sensor.id, label: sensor.name })),
                  ]}
                />
              </FormField>
            </div>
          )}

          {commandType === "CHANGE_SIMULATION_SCENARIO" && (
            <div className="mt-3">
              <FormField label="Scenario" htmlFor="command-scenario">
                <DropdownSelect
                  id="command-scenario"
                  ariaLabel="Scenario"
                  value={scenarioType}
                  onValueChange={setScenarioType}
                  options={[
                    "NORMAL_OPERATION",
                    "TEMPERATURE_SPIKE",
                    "BATTERY_DRAIN",
                    "DEVICE_DISCONNECTION",
                    "VOLTAGE_INSTABILITY",
                    "SENSOR_MALFUNCTION",
                    "HIGH_FREQUENCY_TELEMETRY",
                    "RECOVERY",
                  ].map((scenario) => ({ value: scenario, label: scenario }))}
                />
              </FormField>
            </div>
          )}

          <Button className="mt-4 w-full" disabled={!activeDeviceId || submit.isPending ||
            ((commandType === "ENABLE_SENSOR" || commandType === "DISABLE_SENSOR") && !sensorId)}
            onClick={handleSubmit}>
            <Send size={15} /> Submit command
          </Button>
          {submit.isError && (
            <p className="mt-3 text-xs text-critical">{submit.error instanceof Error ? submit.error.message : "Command failed."}</p>
          )}
        </Card>

        <Card>
          <CardHeader title="Command history" subtitle="Accepted, executed, failed and timed-out operations" />
          {commands.isLoading && <p className="py-8 text-center text-xs text-text-secondary">Loading command history...</p>}
          {commands.isError && <EmptyState icon={Terminal} title="Could not load commands" description="Check the backend connection." />}
          {commands.data?.length === 0 && (
            <EmptyState icon={Terminal} title="No commands yet" description="Submit a command to this device to begin its history." />
          )}
          {commands.data && commands.data.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-border text-[11px] uppercase tracking-wide text-text-secondary">
                    <th className="px-3 py-3">Command</th>
                    <th className="px-3 py-3">Status</th>
                    <th className="px-3 py-3">Created</th>
                    <th className="px-3 py-3">Result</th>
                  </tr>
                </thead>
                <tbody>
                  {commands.data.map((command) => (
                    <tr key={command.id} className="border-b border-border last:border-0 align-top">
                      <td className="px-3 py-3 font-medium text-text-primary">{formatCommand(command.commandType)}</td>
                      <td className="px-3 py-3"><CommandStatusBadge status={command.status} /></td>
                      <td className="px-3 py-3 text-xs text-text-secondary">{new Date(command.createdAt).toLocaleString()}</td>
                      <td className="max-w-md px-3 py-3 text-xs text-text-secondary">{command.response ?? command.failureReason ?? "Pending execution"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      </div>

      <div className="mt-4">
        <Card>
          <CardHeader title="Telemetry processing" subtitle="Live bounded-queue and worker performance" />
          {metrics.data ? (
            <div className="grid grid-cols-2 gap-3 md:grid-cols-4 xl:grid-cols-6">
              <Metric label="Submitted" value={String(metrics.data.submitted)} />
              <Metric label="Processed" value={String(metrics.data.processed)} />
              <Metric label="Queue" value={`${metrics.data.queueDepth}/${metrics.data.queueCapacity}`} />
              <Metric label="Workers" value={String(metrics.data.workerCount)} />
              <Metric label="Average" value={`${metrics.data.averageLatencyMillis} ms`} />
              <Metric label="P95 / P99" value={`${metrics.data.p95LatencyMillis} / ${metrics.data.p99LatencyMillis} ms`} />
            </div>
          ) : (
            <p className="py-6 text-center text-xs text-text-secondary">Loading processing metrics...</p>
          )}
        </Card>
      </div>
    </AppShell>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-lg border border-border bg-bg-elevated/40 p-3">
      <p className="text-[11px] uppercase tracking-wide text-text-secondary">{label}</p>
      <p className="mt-2 text-lg font-semibold tabular-nums text-text-primary">{value}</p>
    </div>
  );
}

function CommandStatusBadge({ status }: { status: DeviceCommandStatus }) {
  const classes: Record<DeviceCommandStatus, string> = {
    ACCEPTED: "bg-accent-primary/15 text-accent-primary",
    EXECUTED: "bg-success/15 text-success",
    FAILED: "bg-critical/15 text-critical",
    TIMED_OUT: "bg-warning/15 text-warning",
  };
  return <span className={`inline-flex rounded-full px-2 py-1 text-[11px] font-medium ${classes[status]}`}>{status}</span>;
}

function formatCommand(type: DeviceCommandType) {
  return type.toLowerCase().replaceAll("_", " ").replace(/\b\w/g, (letter) => letter.toUpperCase());
}
