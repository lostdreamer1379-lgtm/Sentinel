import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { DashboardSchedulingPanel } from "@/components/dashboard/DashboardSchedulingPanel";
import type { AnomalySchedulingSnapshot } from "@/types/anomaly-scheduling";

const snapshot: AnomalySchedulingSnapshot = {
  mode: "MANUAL",
  selectedAlgorithm: "SEVERITY_AGING",
  activeAlgorithmMetrics: {
    algorithm: "SEVERITY_AGING",
    completedSamples: 12,
    successfulSamples: 11,
    failedSamples: 1,
    averageQueueWaitMillis: 4.5,
    p95QueueWaitMillis: 9.2,
    averageProcessingMillis: 2.4,
    p95ProcessingMillis: 4.3,
    throughputPerMinute: 12,
  },
  queueDepth: 2,
  queueCapacity: 1000,
  submitted: 14,
  processed: 13,
  failed: 1,
  synchronousFallbacks: 0,
  averageQueueWaitMillis: 4.5,
  p95QueueWaitMillis: 9.2,
  averageProcessingMillis: 2.4,
  p95ProcessingMillis: 4.3,
  throughputPerMinute: 12,
  windowSampleCount: 12,
  adaptiveCandidate: null,
  consecutiveCandidateWindows: 0,
  lastSwitchAt: "2026-12-31T12:00:00Z",
  algorithms: [
    {
      algorithm: "SEVERITY_AGING",
      sampleCount: 12,
      estimatedAverageWaitMillis: 4.1,
      estimatedP95WaitMillis: 8.7,
      estimatedCriticalP95WaitMillis: 4.3,
      estimatedWarningP95WaitMillis: 8.7,
      estimatedThroughputPerMinute: 6,
      efficiencyScore: 96.2,
    },
  ],
};

describe("DashboardSchedulingPanel", () => {
  it("shows live selected-algorithm details and updates when selection changes", () => {
    const { rerender } = render(<DashboardSchedulingPanel snapshot={snapshot} />);

    expect(screen.getByRole("heading", { name: "Severity priority with aging" })).toBeInTheDocument();
    expect(screen.getByText("Pinned manually")).toBeInTheDocument();
    expect(screen.getByText("12 / min")).toBeInTheDocument();

    rerender(
      <DashboardSchedulingPanel
        snapshot={{
          ...snapshot,
          mode: "AUTO",
          selectedAlgorithm: "DEVICE_ROUND_ROBIN",
          activeAlgorithmMetrics: {
            ...snapshot.activeAlgorithmMetrics,
            algorithm: "DEVICE_ROUND_ROBIN",
            completedSamples: 30,
            successfulSamples: 30,
            failedSamples: 0,
            throughputPerMinute: 30,
          },
          algorithms: [
            {
              ...snapshot.algorithms[0],
              algorithm: "DEVICE_ROUND_ROBIN",
              estimatedThroughputPerMinute: 18,
            },
          ],
        }}
      />,
    );

    expect(screen.getByRole("heading", { name: "Per-device round-robin" })).toBeInTheDocument();
    expect(screen.getByText("Adaptive selection")).toBeInTheDocument();
    expect(screen.getByText("30 / min")).toBeInTheDocument();
  });
});
