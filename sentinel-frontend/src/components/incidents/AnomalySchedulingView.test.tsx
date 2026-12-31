import { fireEvent, render, screen, within } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { AnomalySchedulingView } from "@/components/incidents/AnomalySchedulingView";
import type { AnomalySchedulingSnapshot } from "@/types/anomaly-scheduling";

const snapshot: AnomalySchedulingSnapshot = {
  mode: "AUTO",
  selectedAlgorithm: "FIFO",
  activeAlgorithmMetrics: {
    algorithm: "FIFO",
    completedSamples: 21,
    successfulSamples: 20,
    failedSamples: 1,
    averageQueueWaitMillis: 4.2,
    p95QueueWaitMillis: 9.1,
    averageProcessingMillis: 2.8,
    p95ProcessingMillis: 4.7,
    throughputPerMinute: 21,
  },
  queueDepth: 3,
  queueCapacity: 1000,
  submitted: 24,
  processed: 21,
  failed: 0,
  synchronousFallbacks: 0,
  averageQueueWaitMillis: 4.2,
  p95QueueWaitMillis: 9.1,
  averageProcessingMillis: 2.8,
  p95ProcessingMillis: 4.7,
  throughputPerMinute: 21,
  windowSampleCount: 21,
  adaptiveCandidate: "SEVERITY_AGING",
  consecutiveCandidateWindows: 2,
  lastSwitchAt: null,
  algorithms: [
    {
      algorithm: "FIFO",
      sampleCount: 21,
      estimatedAverageWaitMillis: 4.2,
      estimatedP95WaitMillis: 9.1,
      estimatedCriticalP95WaitMillis: 8,
      estimatedWarningP95WaitMillis: 9.1,
      estimatedThroughputPerMinute: 21,
      efficiencyScore: 93.4,
    },
    {
      algorithm: "SEVERITY_AGING",
      sampleCount: 21,
      estimatedAverageWaitMillis: 3.1,
      estimatedP95WaitMillis: 7.5,
      estimatedCriticalP95WaitMillis: 5.2,
      estimatedWarningP95WaitMillis: 7.5,
      estimatedThroughputPerMinute: 21,
      efficiencyScore: 94.2,
    },
    {
      algorithm: "DEVICE_ROUND_ROBIN",
      sampleCount: 21,
      estimatedAverageWaitMillis: 4.8,
      estimatedP95WaitMillis: 10.1,
      estimatedCriticalP95WaitMillis: 9.2,
      estimatedWarningP95WaitMillis: 10.1,
      estimatedThroughputPerMinute: 20,
      efficiencyScore: 92.1,
    },
  ],
};

describe("AnomalySchedulingView", () => {
  it("shows actual queue metrics and shadow estimates for all algorithms", () => {
    render(
      <AnomalySchedulingView
        snapshot={snapshot}
        isLoading={false}
        isError={false}
        isPending={false}
        canManage
        onEnableAuto={vi.fn()}
        onSelectAlgorithm={vi.fn()}
      />,
    );

    expect(screen.getByText("Incoming anomaly scheduling")).toBeInTheDocument();
    expect(screen.getByText("Actual p95 wait")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "First in, first out" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Severity priority with aging" })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Per-device round-robin" })).toBeInTheDocument();
    expect(screen.getByText(/current candidate \(2\/3 windows\)/)).toBeInTheDocument();

    const activeCard = screen.getByRole("heading", { name: "First in, first out" }).closest("section");
    const shadowCard = screen.getByRole("heading", { name: "Severity priority with aging" }).closest("section");
    expect(activeCard && within(activeCard).getByText("Actual p95 queue wait")).toBeInTheDocument();
    expect(shadowCard && within(shadowCard).getByText("Estimated p95 wait")).toBeInTheDocument();
  });

  it("pins a manually selected algorithm", () => {
    const onSelectAlgorithm = vi.fn();
    render(
      <AnomalySchedulingView
        snapshot={snapshot}
        isLoading={false}
        isError={false}
        isPending={false}
        canManage
        onEnableAuto={vi.fn()}
        onSelectAlgorithm={onSelectAlgorithm}
      />,
    );

    const roundRobin = screen.getByRole("heading", { name: "Per-device round-robin" }).closest("section");
    if (!roundRobin) throw new Error("Round-robin card not found.");
    fireEvent.click(within(roundRobin).getByRole("button", { name: "Pin this algorithm" }));

    expect(onSelectAlgorithm).toHaveBeenCalledWith("DEVICE_ROUND_ROBIN");
  });
});
