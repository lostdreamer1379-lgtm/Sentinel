import { useDeviceHealth } from "@/hooks/useHealth";

/**
 * Shows the explainable health factor breakdown for one device — the
 * frontend's rendering of DeviceHealthCalculator's documented scoring (see
 * that class's Javadoc). Every number here traces back to a named,
 * explained factor from the backend; nothing is computed or guessed
 * client-side.
 */
export function DeviceHealthBreakdown({ deviceId }: { deviceId: string }) {
  const { data: health, isLoading, isError } = useDeviceHealth(deviceId);

  if (isLoading) {
    return <p className="px-4 py-3 text-xs text-text-secondary">Loading health breakdown...</p>;
  }

  if (isError || !health) {
    return <p className="px-4 py-3 text-xs text-text-secondary">Could not load health data.</p>;
  }

  return (
    <div className="space-y-2 bg-bg-main/40 px-4 py-3">
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold text-text-primary">Overall Health</span>
        <span className="text-sm font-semibold tabular-nums text-text-primary">{health.score}%</span>
      </div>
      {health.factors.map((factor) => (
        <div key={factor.name} className="flex items-center justify-between gap-4 text-xs">
          <div className="min-w-0">
            <p className="font-medium text-text-secondary">{factor.name}</p>
            <p className="truncate text-text-secondary/70">{factor.explanation}</p>
          </div>
          <span className="shrink-0 tabular-nums text-text-secondary">
            {factor.points}/{factor.maxPoints}
          </span>
        </div>
      ))}
    </div>
  );
}
