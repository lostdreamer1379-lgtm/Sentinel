import { Activity, AlertTriangle, Gauge, Radio, Timer, type LucideIcon } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Card, CardHeader } from "@/components/ui/Card";
import { EmptyState } from "@/components/ui/EmptyState";
import {
  ANOMALY_SCHEDULING_ALGORITHM_DESCRIPTIONS,
  ANOMALY_SCHEDULING_ALGORITHM_LABELS,
} from "@/lib/anomaly-scheduling";
import type {
  AnomalyAlgorithmMetrics,
  AnomalySchedulingAlgorithm,
  AnomalySchedulingSnapshot,
} from "@/types/anomaly-scheduling";

interface AnomalySchedulingViewProps {
  snapshot?: AnomalySchedulingSnapshot;
  isLoading: boolean;
  isError: boolean;
  isPending: boolean;
  updateError?: string;
  canManage: boolean;
  onEnableAuto: () => void;
  onSelectAlgorithm: (algorithm: AnomalySchedulingAlgorithm) => void;
}

export function AnomalySchedulingView({
  snapshot,
  isLoading,
  isError,
  isPending,
  updateError,
  canManage,
  onEnableAuto,
  onSelectAlgorithm,
}: AnomalySchedulingViewProps) {
  if (isLoading) {
    return <Card><p className="py-8 text-center text-xs text-text-secondary">Loading scheduler metrics...</p></Card>;
  }
  if (isError || !snapshot) {
    return <Card><EmptyState icon={Activity} title="Scheduling metrics unavailable"
      description="Could not load the anomaly scheduler status. Check the backend connection." /></Card>;
  }

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader
          title="Incoming anomaly scheduling"
          subtitle="Live dispatch metrics and shadow estimates for the recent 60-second workload"
          action={
            <span className={`rounded-full px-3 py-1.5 text-xs font-semibold ${
              snapshot.mode === "AUTO" ? "bg-success/10 text-success" : "bg-warning/10 text-warning"
            }`}>
              {snapshot.mode === "AUTO" ? "Adaptive mode" : "Manual mode"}
            </span>
          }
        />
        <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <Metric icon={Radio} label="Active algorithm" value={ANOMALY_SCHEDULING_ALGORITHM_LABELS[snapshot.selectedAlgorithm]} />
          <Metric icon={Activity} label="Queue" value={`${snapshot.queueDepth} / ${snapshot.queueCapacity}`} />
          <Metric icon={Timer} label="Actual p95 wait" value={`${snapshot.p95QueueWaitMillis.toFixed(1)} ms`} />
          <Metric icon={Gauge} label="Actual throughput" value={`${snapshot.throughputPerMinute.toFixed(0)} / min`} />
        </div>
        <div className="mt-3 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <Metric icon={Activity} label="Processed / submitted" value={`${snapshot.processed} / ${snapshot.submitted}`} />
          <Metric icon={AlertTriangle} label="Dispatch failures" value={String(snapshot.failed)} />
          <Metric icon={Timer} label="Average processing" value={`${snapshot.averageProcessingMillis.toFixed(2)} ms`} />
          <Metric icon={Radio} label="Synchronous fallbacks" value={String(snapshot.synchronousFallbacks)} />
        </div>
        {snapshot.mode === "AUTO" && (
          <p className="mt-3 text-xs text-text-secondary">
            Adaptive selection requires at least 10 completed samples and a 10% score improvement across three consecutive 60-second windows.{" "}
            {snapshot.windowSampleCount < 10
              ? `Waiting for more samples (${snapshot.windowSampleCount}/10).`
              : snapshot.adaptiveCandidate
                ? `${ANOMALY_SCHEDULING_ALGORITHM_LABELS[snapshot.adaptiveCandidate]} is the current candidate (${snapshot.consecutiveCandidateWindows}/3 windows).`
                : "No switch candidate currently meets the threshold."}
          </p>
        )}
        {canManage && (
          <div className="mt-4 border-t border-border pt-4">
            <Button variant="secondary" disabled={isPending || snapshot.mode === "AUTO"} onClick={onEnableAuto}>
              Enable adaptive selection
            </Button>
            {updateError && <p role="alert" className="mt-2 text-xs text-critical">{updateError}</p>}
          </div>
        )}
      </Card>

      <Card>
        <CardHeader title="Algorithm comparison" subtitle="Shadow estimates replay the same recent arrivals; only the selected algorithm dispatches real incidents." />
        <div className="grid gap-3 xl:grid-cols-3">
          {snapshot.algorithms.map((metrics) => (
            <AlgorithmCard
              key={metrics.algorithm}
              metrics={metrics}
              activeMetrics={snapshot.activeAlgorithmMetrics}
              queueDepth={snapshot.queueDepth}
              queueCapacity={snapshot.queueCapacity}
              selected={metrics.algorithm === snapshot.selectedAlgorithm}
              mode={snapshot.mode}
              isPending={isPending}
              canManage={canManage}
              onSelect={() => onSelectAlgorithm(metrics.algorithm)}
            />
          ))}
        </div>
        <p className="mt-4 text-[11px] leading-relaxed text-text-secondary">
          Shadow wait/throughput values are estimates, not three simultaneous production runs. The active queue is bounded;
          if it fills, the scheduler falls back to synchronous incident handling instead of dropping an anomaly.
          Efficiency scores weight estimated p95 wait 70% and estimated throughput 30%. Algorithm selection is shared in
          memory and returns to adaptive FIFO after a backend restart.
        </p>
      </Card>
    </div>
  );
}

function AlgorithmCard({
  metrics,
  activeMetrics,
  queueDepth,
  queueCapacity,
  selected,
  mode,
  isPending,
  canManage,
  onSelect,
}: {
  metrics: AnomalyAlgorithmMetrics;
  activeMetrics: AnomalySchedulingSnapshot["activeAlgorithmMetrics"];
  queueDepth: number;
  queueCapacity: number;
  selected: boolean;
  mode: "AUTO" | "MANUAL";
  isPending: boolean;
  canManage: boolean;
  onSelect: () => void;
}) {
  return (
    <section className={`rounded-lg border p-4 ${selected ? "border-accent-primary/50 bg-accent-primary/5" : "border-border bg-bg-main/40"}`}>
      <div className="flex items-start justify-between gap-3">
        <div>
          <h3 className="text-sm font-semibold text-text-primary">{ANOMALY_SCHEDULING_ALGORITHM_LABELS[metrics.algorithm]}</h3>
          <p className="mt-1 text-xs leading-relaxed text-text-secondary">{ANOMALY_SCHEDULING_ALGORITHM_DESCRIPTIONS[metrics.algorithm]}</p>
        </div>
        {selected && (
          <span className="shrink-0 rounded-full bg-accent-primary/15 px-2 py-1 text-[10px] font-semibold text-accent-primary">
            {mode === "MANUAL" ? "Pinned · live" : "Active · live"}
          </span>
        )}
      </div>
      {selected ? (
        <>
          <dl className="mt-4 grid grid-cols-2 gap-x-3 gap-y-2 border-t border-border pt-3 text-xs">
            <MetricValue label="Actual p95 queue wait" value={`${activeMetrics.p95QueueWaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Actual average queue wait" value={`${activeMetrics.averageQueueWaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Actual throughput" value={`${activeMetrics.throughputPerMinute.toFixed(0)} / min`} />
            <MetricValue label="Average processing" value={`${activeMetrics.averageProcessingMillis.toFixed(2)} ms`} />
            <MetricValue label="Processing p95" value={`${activeMetrics.p95ProcessingMillis.toFixed(2)} ms`} />
            <MetricValue label="Queue depth" value={`${queueDepth} / ${queueCapacity}`} />
            <MetricValue label="Completed · last 60 sec" value={String(activeMetrics.completedSamples)} />
            <MetricValue label="Failures · last 60 sec" value={String(activeMetrics.failedSamples)} />
          </dl>
          <p className="mt-3 text-[10px] text-text-secondary">
            Actual measurements for this active policy; {activeMetrics.completedSamples} completed samples in the last 60 seconds.
          </p>
        </>
      ) : (
        <>
          <dl className="mt-4 grid grid-cols-2 gap-x-3 gap-y-2 border-t border-border pt-3 text-xs">
            <MetricValue label="Estimated p95 wait" value={`${metrics.estimatedP95WaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Estimated average" value={`${metrics.estimatedAverageWaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Estimated critical p95" value={`${metrics.estimatedCriticalP95WaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Estimated warning p95" value={`${metrics.estimatedWarningP95WaitMillis.toFixed(1)} ms`} />
            <MetricValue label="Estimated throughput" value={`${metrics.estimatedThroughputPerMinute.toFixed(0)} / min`} />
            <MetricValue label="Estimated efficiency" value={`${metrics.efficiencyScore.toFixed(1)} / 100`} />
          </dl>
          <p className="mt-3 text-[10px] text-text-secondary">{metrics.sampleCount} completed samples in comparison window</p>
        </>
      )}
      {canManage && (
        <Button className="mt-3 w-full" variant={selected ? "secondary" : "primary"}
          disabled={isPending || (selected && mode === "MANUAL")}
          onClick={onSelect}>
          {selected && mode === "MANUAL" ? "Pinned algorithm" : "Pin this algorithm"}
        </Button>
      )}
    </section>
  );
}

function Metric({
  icon: Icon,
  label,
  value,
}: {
  icon: LucideIcon;
  label: string;
  value: string;
}) {
  return (
    <div className="rounded-lg border border-border bg-bg-main/40 p-3">
      <p className="flex items-center gap-1.5 text-[10px] uppercase tracking-wide text-text-secondary"><Icon size={12} />{label}</p>
      <p className="mt-2 truncate text-sm font-semibold tabular-nums text-text-primary">{value}</p>
    </div>
  );
}

function MetricValue({ label, value }: { label: string; value: string }) {
  return <div><dt className="text-[10px] text-text-secondary">{label}</dt><dd className="mt-0.5 font-medium tabular-nums text-text-primary">{value}</dd></div>;
}
