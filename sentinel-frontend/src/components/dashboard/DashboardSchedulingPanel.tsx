import {
  ANOMALY_SCHEDULING_ALGORITHM_DESCRIPTIONS,
  ANOMALY_SCHEDULING_ALGORITHM_LABELS,
} from "@/lib/anomaly-scheduling";
import type { AnomalySchedulingSnapshot } from "@/types/anomaly-scheduling";

export function DashboardSchedulingPanel({ snapshot }: { snapshot: AnomalySchedulingSnapshot }) {
  const active = snapshot.activeAlgorithmMetrics;
  const shadow = snapshot.algorithms.find((metrics) => metrics.algorithm === snapshot.selectedAlgorithm);
  const modeLabel = snapshot.mode === "MANUAL" ? "Pinned manually" : "Adaptive selection";

  return (
    <div aria-live="polite">
      <div className="mb-3 flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[10px] font-semibold uppercase tracking-wide text-accent-primary">Active scheduling algorithm</p>
          <h3 className="mt-1 text-base font-semibold text-text-primary">
            {ANOMALY_SCHEDULING_ALGORITHM_LABELS[snapshot.selectedAlgorithm]}
          </h3>
          <p className="mt-1 text-xs leading-relaxed text-text-secondary">
            {ANOMALY_SCHEDULING_ALGORITHM_DESCRIPTIONS[snapshot.selectedAlgorithm]}
          </p>
        </div>
        <span className={`rounded-full px-3 py-1 text-[10px] font-semibold ${
          snapshot.mode === "MANUAL" ? "bg-warning/10 text-warning" : "bg-success/10 text-success"
        }`}>
          {modeLabel}
        </span>
      </div>
      <dl className="grid grid-cols-2 gap-x-3 gap-y-3 border-t border-border pt-3 sm:grid-cols-3">
        <StatusField label="Queue depth" value={`${snapshot.queueDepth} / ${snapshot.queueCapacity}`} />
        <StatusField label="Actual p95 queue wait" value={`${active.p95QueueWaitMillis.toFixed(1)} ms`} />
        <StatusField label="Actual average queue wait" value={`${active.averageQueueWaitMillis.toFixed(1)} ms`} />
        <StatusField label="Actual throughput · last 60 sec" value={`${active.throughputPerMinute.toFixed(0)} / min`} />
        <StatusField label="Average / p95 processing" value={`${active.averageProcessingMillis.toFixed(2)} / ${active.p95ProcessingMillis.toFixed(2)} ms`} />
        <StatusField label="Completed · last 60 sec" value={String(active.completedSamples)} />
        <StatusField label="Successful · last 60 sec" value={String(active.successfulSamples)} />
        <StatusField label="Failed · last 60 sec" value={String(active.failedSamples)} />
        <StatusField label="Last algorithm switch" value={snapshot.lastSwitchAt ? new Date(snapshot.lastSwitchAt).toLocaleTimeString() : "Since startup"} />
      </dl>
      {shadow && (
        <div className="mt-4 rounded-lg border border-border bg-bg-main/40 p-3">
          <p className="text-[10px] font-semibold uppercase tracking-wide text-text-secondary">Shadow comparison · estimate</p>
          <dl className="mt-2 grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
            <StatusField label="Estimated p95" value={`${shadow.estimatedP95WaitMillis.toFixed(1)} ms`} />
            <StatusField label="Critical / warning p95" value={`${shadow.estimatedCriticalP95WaitMillis.toFixed(1)} / ${shadow.estimatedWarningP95WaitMillis.toFixed(1)} ms`} />
            <StatusField label="Estimated throughput" value={`${shadow.estimatedThroughputPerMinute.toFixed(0)} / min`} />
            <StatusField label="Efficiency score" value={`${shadow.efficiencyScore.toFixed(1)} / 100`} />
          </dl>
        </div>
      )}
      <p className="mt-3 text-[10px] text-text-secondary">
        Actual policy-specific values update every 2 seconds and cover completed dispatches in the last 60 seconds.
        Changing the selected algorithm updates this panel from the shared scheduler state.
      </p>
    </div>
  );
}

function StatusField({ label, value }: { label: string; value: string }) {
  return (
    <div className="min-w-0">
      <dt className="text-[10px] uppercase tracking-wide text-text-secondary">{label}</dt>
      <dd className="mt-1 break-words text-xs font-medium tabular-nums text-text-primary">{value}</dd>
    </div>
  );
}
