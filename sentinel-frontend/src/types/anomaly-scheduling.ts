export type AnomalySchedulingAlgorithm = "FIFO" | "SEVERITY_AGING" | "DEVICE_ROUND_ROBIN";
export type AnomalySchedulingMode = "AUTO" | "MANUAL";

export interface AnomalyAlgorithmMetrics {
  algorithm: AnomalySchedulingAlgorithm;
  sampleCount: number;
  estimatedAverageWaitMillis: number;
  estimatedP95WaitMillis: number;
  estimatedCriticalP95WaitMillis: number;
  estimatedWarningP95WaitMillis: number;
  estimatedThroughputPerMinute: number;
  efficiencyScore: number;
}

export interface AnomalyActiveAlgorithmMetrics {
  algorithm: AnomalySchedulingAlgorithm;
  completedSamples: number;
  successfulSamples: number;
  failedSamples: number;
  averageQueueWaitMillis: number;
  p95QueueWaitMillis: number;
  averageProcessingMillis: number;
  p95ProcessingMillis: number;
  throughputPerMinute: number;
}

export interface AnomalySchedulingSnapshot {
  mode: AnomalySchedulingMode;
  selectedAlgorithm: AnomalySchedulingAlgorithm;
  activeAlgorithmMetrics: AnomalyActiveAlgorithmMetrics;
  queueDepth: number;
  queueCapacity: number;
  submitted: number;
  processed: number;
  failed: number;
  synchronousFallbacks: number;
  averageQueueWaitMillis: number;
  p95QueueWaitMillis: number;
  averageProcessingMillis: number;
  p95ProcessingMillis: number;
  throughputPerMinute: number;
  windowSampleCount: number;
  adaptiveCandidate: AnomalySchedulingAlgorithm | null;
  consecutiveCandidateWindows: number;
  lastSwitchAt: string | null;
  algorithms: AnomalyAlgorithmMetrics[];
}
