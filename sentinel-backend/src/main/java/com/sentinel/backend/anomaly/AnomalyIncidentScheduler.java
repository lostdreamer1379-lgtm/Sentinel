package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyIncidentDispatcher;
import com.sentinel.core.anomaly.AnomalySeverity;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class AnomalyIncidentScheduler implements AnomalyIncidentDispatcher {
    private static final Logger log = LoggerFactory.getLogger(AnomalyIncidentScheduler.class);
    private static final int QUEUE_CAPACITY = 1_000;
    private static final int HISTORY_CAPACITY = 500;
    private static final int MINIMUM_WINDOW_SAMPLES = 10;
    private static final Duration METRIC_WINDOW = Duration.ofSeconds(60);

    private final Object monitor = new Object();
    private final Object incidentWriteLock = new Object();
    private final List<WorkItem> queue = new ArrayList<>(QUEUE_CAPACITY);
    private final Deque<WorkSample> history = new ArrayDeque<>(HISTORY_CAPACITY);
    private final AtomicLong sequence = new AtomicLong();
    private final TransactionalAnomalyIncidentWriter incidentWriter;
    private final Thread worker;

    private AnomalySchedulingMode mode = AnomalySchedulingMode.AUTO;
    private AnomalySchedulingAlgorithm selectedAlgorithm = AnomalySchedulingAlgorithm.FIFO;
    private AnomalySchedulingAlgorithm adaptiveCandidate;
    private int consecutiveCandidateWindows;
    private String lastServedDevice;
    private Instant lastSwitchAt;
    private long submitted;
    private long processed;
    private long failed;
    private long synchronousFallbacks;
    private long historyGeneration;
    private boolean stopping;

    AnomalyIncidentScheduler(TransactionalAnomalyIncidentWriter incidentWriter) {
        this.incidentWriter = incidentWriter;
        this.worker = new Thread(this::workLoop, "sentinel-anomaly-incident-scheduler");
        this.worker.setDaemon(true);
    }

    @PostConstruct
    void start() {
        worker.start();
    }

    @Override
    public void dispatch(Anomaly anomaly, Instant detectedAt) {
        WorkItem item;
        boolean fallback;
        synchronized (monitor) {
            item = new WorkItem(sequence.incrementAndGet(), anomaly, detectedAt, Instant.now(), historyGeneration);
            submitted++;
            fallback = stopping || queue.size() >= QUEUE_CAPACITY;
            if (fallback) {
                synchronousFallbacks++;
            } else {
                queue.add(item);
                monitor.notifyAll();
            }
        }
        if (fallback) {
            process(item, null);
        }
    }

    /** Clears queued, stale anomaly dispatches before deleting persisted anomaly history. */
    public void clearAnomalyHistory(Runnable clearPersistedHistory) {
        synchronized (monitor) {
            historyGeneration++;
            queue.clear();
        }
        // Let an active writer finish first. Any item it picked before the generation
        // changed will be skipped by process() if it has not entered the write yet.
        synchronized (incidentWriteLock) {
            clearPersistedHistory.run();
        }
    }

    public AnomalySchedulingSnapshot snapshot() {
        synchronized (monitor) {
            Instant now = Instant.now();
            List<WorkSample> window = recentSamples(now);
            List<AnomalyAlgorithmMetrics> comparisons = compareAlgorithms(window, now);
            List<Double> waits = window.stream().map(WorkSample::queueWaitMillis).toList();
            List<Double> durations = window.stream().map(WorkSample::processingMillis).toList();
            long completedInWindow = window.stream().filter(sample -> !sample.completedAt().isBefore(now.minus(METRIC_WINDOW))).count();

            return new AnomalySchedulingSnapshot(
                    mode,
                    selectedAlgorithm,
                    activeAlgorithmMetrics(selectedAlgorithm, window),
                    queue.size(),
                    QUEUE_CAPACITY,
                    submitted,
                    processed,
                    failed,
                    synchronousFallbacks,
                    average(waits),
                    percentile(waits, 95),
                    average(durations),
                    percentile(durations, 95),
                    completedInWindow,
                    window.size(),
                    adaptiveCandidate,
                    consecutiveCandidateWindows,
                    lastSwitchAt,
                    comparisons);
        }
    }

    public void updateSelection(AnomalySchedulingMode requestedMode, AnomalySchedulingAlgorithm algorithm) {
        synchronized (monitor) {
            mode = requestedMode;
            if (requestedMode == AnomalySchedulingMode.MANUAL) {
                if (selectedAlgorithm != algorithm) {
                    selectedAlgorithm = algorithm;
                    lastSwitchAt = Instant.now();
                }
            }
            adaptiveCandidate = null;
            consecutiveCandidateWindows = 0;
        }
    }

    @Scheduled(fixedDelay = 60_000)
    public void evaluateAdaptiveSelection() {
        synchronized (monitor) {
            if (mode != AnomalySchedulingMode.AUTO) {
                adaptiveCandidate = null;
                consecutiveCandidateWindows = 0;
                return;
            }

            Instant now = Instant.now();
            List<WorkSample> window = recentSamples(now);
            if (window.size() < MINIMUM_WINDOW_SAMPLES) {
                adaptiveCandidate = null;
                consecutiveCandidateWindows = 0;
                return;
            }

            List<AnomalyAlgorithmMetrics> metrics = compareAlgorithms(window, now);
            AnomalyAlgorithmMetrics current = metrics.stream()
                    .filter(metric -> metric.algorithm() == selectedAlgorithm).findFirst().orElseThrow();
            AnomalyAlgorithmMetrics best = metrics.stream()
                    .max(Comparator.comparingDouble(AnomalyAlgorithmMetrics::efficiencyScore)).orElseThrow();
            double requiredImprovement = Math.max(2.0, current.efficiencyScore() * 0.10);
            if (best.algorithm() == selectedAlgorithm
                    || best.efficiencyScore() - current.efficiencyScore() < requiredImprovement) {
                adaptiveCandidate = null;
                consecutiveCandidateWindows = 0;
                return;
            }

            if (best.algorithm() == adaptiveCandidate) {
                consecutiveCandidateWindows++;
            } else {
                adaptiveCandidate = best.algorithm();
                consecutiveCandidateWindows = 1;
            }

            if (consecutiveCandidateWindows >= 3) {
                selectedAlgorithm = best.algorithm();
                lastSwitchAt = now;
                log.info("Adaptive anomaly scheduler selected {} after three improved metric windows",
                        selectedAlgorithm);
                adaptiveCandidate = null;
                consecutiveCandidateWindows = 0;
            }
        }
    }

    private void workLoop() {
        while (true) {
            WorkItem item;
            AnomalySchedulingAlgorithm dispatchAlgorithm;
            synchronized (monitor) {
                while (queue.isEmpty() && !stopping) {
                    try {
                        monitor.wait();
                    } catch (InterruptedException exception) {
                        if (stopping) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                }
                if (queue.isEmpty() && stopping) {
                    return;
                }
                dispatchAlgorithm = selectedAlgorithm;
                int selectedIndex = selectIndex(queue, dispatchAlgorithm, Instant.now(), lastServedDevice);
                item = queue.remove(selectedIndex);
                lastServedDevice = item.deviceId();
            }
            process(item, dispatchAlgorithm);
        }
    }

    private void process(WorkItem item, AnomalySchedulingAlgorithm dispatchAlgorithm) {
        long startNanos = System.nanoTime();
        double waitMillis = 0;
        boolean success = false;
        try {
            synchronized (incidentWriteLock) {
                synchronized (monitor) {
                    if (item.historyGeneration() != historyGeneration) {
                        success = true;
                        return;
                    }
                }
                waitMillis = Math.max(0, Duration.between(item.enqueuedAt(), Instant.now()).toNanos() / 1_000_000.0);
                incidentWriter.record(item.anomaly(), item.detectedAt());
            }
            success = true;
        } catch (RuntimeException exception) {
            log.error("Failed to persist incident update for anomaly {}", item.anomaly().id(), exception);
        } finally {
            double processingMillis = (System.nanoTime() - startNanos) / 1_000_000.0;
            synchronized (monitor) {
                if (success) {
                    processed++;
                } else {
                    failed++;
                }
                history.addLast(new WorkSample(item.sequence(), item.anomaly().deviceId().toString(),
                        item.anomaly().severity(), item.enqueuedAt(), processingMillis, waitMillis,
                        Instant.now(), dispatchAlgorithm, success));
                while (history.size() > HISTORY_CAPACITY) {
                    history.removeFirst();
                }
            }
        }
    }

    private List<WorkSample> recentSamples(Instant now) {
        Instant windowStart = now.minus(METRIC_WINDOW);
        return history.stream().filter(sample -> !sample.completedAt().isBefore(windowStart)).toList();
    }

    private AnomalyActiveAlgorithmMetrics activeAlgorithmMetrics(AnomalySchedulingAlgorithm algorithm,
                                                                  List<WorkSample> samples) {
        List<WorkSample> activeSamples = samples.stream()
                .filter(sample -> sample.algorithm() == algorithm)
                .toList();
        List<Double> waits = activeSamples.stream().map(WorkSample::queueWaitMillis).toList();
        List<Double> durations = activeSamples.stream().map(WorkSample::processingMillis).toList();
        long successfulSamples = activeSamples.stream().filter(WorkSample::successful).count();
        return new AnomalyActiveAlgorithmMetrics(
                algorithm,
                activeSamples.size(),
                successfulSamples,
                activeSamples.size() - successfulSamples,
                average(waits),
                percentile(waits, 95),
                average(durations),
                percentile(durations, 95),
                activeSamples.size());
    }

    private List<AnomalyAlgorithmMetrics> compareAlgorithms(List<WorkSample> samples, Instant now) {
        if (samples.isEmpty()) {
            return List.of(
                    emptyMetrics(AnomalySchedulingAlgorithm.FIFO),
                    emptyMetrics(AnomalySchedulingAlgorithm.SEVERITY_AGING),
                    emptyMetrics(AnomalySchedulingAlgorithm.DEVICE_ROUND_ROBIN));
        }

        List<SimulationMetrics> simulated = new ArrayList<>();
        for (AnomalySchedulingAlgorithm algorithm : AnomalySchedulingAlgorithm.values()) {
            simulated.add(simulate(algorithm, samples, now));
        }
        double maxThroughput = simulated.stream().mapToDouble(SimulationMetrics::throughputPerMinute).max().orElse(0);

        return simulated.stream().map(metric -> {
            double latencyScore = 100.0 / (1.0 + metric.p95WaitMillis() / 1_000.0);
            double throughputScore = maxThroughput == 0 ? 0
                    : metric.throughputPerMinute() / maxThroughput * 100.0;
            double score = metric.sampleCount() == 0 ? 0 : latencyScore * 0.7 + throughputScore * 0.3;
            return new AnomalyAlgorithmMetrics(metric.algorithm(), metric.sampleCount(),
                    round(metric.averageWaitMillis()), round(metric.p95WaitMillis()),
                    round(metric.criticalP95WaitMillis()), round(metric.warningP95WaitMillis()),
                    round(metric.throughputPerMinute()), round(score));
        }).toList();
    }

    private SimulationMetrics simulate(AnomalySchedulingAlgorithm algorithm, List<WorkSample> samples, Instant now) {
        List<WorkSample> remaining = new ArrayList<>(samples);
        remaining.sort(Comparator.comparingLong(WorkSample::sequence));
        List<Double> waits = new ArrayList<>(samples.size());
        List<Double> criticalWaits = new ArrayList<>();
        List<Double> warningWaits = new ArrayList<>();
        Instant clock = remaining.stream().map(WorkSample::enqueuedAt).min(Instant::compareTo).orElse(now);
        Instant windowStart = now.minus(METRIC_WINDOW);
        String lastDevice = null;
        long completedInWindow = 0;

        while (!remaining.isEmpty()) {
            Instant selectionTime = clock;
            List<WorkSample> available = remaining.stream()
                    .filter(sample -> !sample.enqueuedAt().isAfter(selectionTime)).toList();
            if (available.isEmpty()) {
                clock = remaining.stream().map(WorkSample::enqueuedAt).min(Instant::compareTo).orElseThrow();
                Instant nextArrival = clock;
                available = remaining.stream().filter(sample -> !sample.enqueuedAt().isAfter(nextArrival)).toList();
            }
            int selectedIndex = selectIndex(available, algorithm, clock, lastDevice);
            WorkSample selected = available.get(selectedIndex);
            remaining.remove(selected);
            double waitMillis = Math.max(0, Duration.between(selected.enqueuedAt(), clock).toNanos() / 1_000_000.0);
            waits.add(waitMillis);
            if (selected.severity() == AnomalySeverity.CRITICAL) {
                criticalWaits.add(waitMillis);
            } else {
                warningWaits.add(waitMillis);
            }

            clock = clock.plusNanos((long) (selected.processingMillis() * 1_000_000.0));
            if (!clock.isBefore(windowStart) && !clock.isAfter(now)) {
                completedInWindow++;
            }
            lastDevice = selected.deviceId();
        }

        return new SimulationMetrics(algorithm, samples.size(), average(waits), percentile(waits, 95),
                percentile(criticalWaits, 95), percentile(warningWaits, 95), completedInWindow);
    }

    private int selectIndex(List<? extends SchedulableItem> items, AnomalySchedulingAlgorithm algorithm,
                            Instant now, String lastDevice) {
        if (algorithm == AnomalySchedulingAlgorithm.FIFO) {
            return indexOfOldest(items);
        }
        if (algorithm == AnomalySchedulingAlgorithm.DEVICE_ROUND_ROBIN) {
            int oldestDifferentDevice = -1;
            long oldestSequence = Long.MAX_VALUE;
            int oldestIndex = indexOfOldest(items);
            for (int index = 0; index < items.size(); index++) {
                SchedulableItem item = items.get(index);
                if (!item.deviceId().equals(lastDevice) && item.sequence() < oldestSequence) {
                    oldestSequence = item.sequence();
                    oldestDifferentDevice = index;
                }
            }
            return oldestDifferentDevice >= 0 ? oldestDifferentDevice : oldestIndex;
        }

        int bestIndex = 0;
        long bestScore = Long.MIN_VALUE;
        long oldestSequence = Long.MAX_VALUE;
        for (int index = 0; index < items.size(); index++) {
            SchedulableItem item = items.get(index);
            long ageSeconds = Math.max(0, Duration.between(item.enqueuedAt(), now).toSeconds());
            long score = (item.severity() == AnomalySeverity.CRITICAL ? 60 : 0) + ageSeconds;
            if (score > bestScore || (score == bestScore && item.sequence() < oldestSequence)) {
                bestIndex = index;
                bestScore = score;
                oldestSequence = item.sequence();
            }
        }
        return bestIndex;
    }

    private int indexOfOldest(List<? extends SchedulableItem> items) {
        int result = 0;
        long oldest = Long.MAX_VALUE;
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).sequence() < oldest) {
                oldest = items.get(index).sequence();
                result = index;
            }
        }
        return result;
    }

    private AnomalyAlgorithmMetrics emptyMetrics(AnomalySchedulingAlgorithm algorithm) {
        return new AnomalyAlgorithmMetrics(algorithm, 0, 0, 0, 0, 0, 0, 0);
    }

    private double average(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private double percentile(List<Double> values, int percentile) {
        if (values.isEmpty()) {
            return 0;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int index = Math.max(0, Math.min(sorted.size() - 1, (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1));
        return sorted.get(index);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @PreDestroy
    public void shutdown() {
        synchronized (monitor) {
            stopping = true;
            monitor.notifyAll();
        }
        try {
            worker.join(10_000);
            if (worker.isAlive()) {
                worker.interrupt();
            }
        } catch (InterruptedException exception) {
            worker.interrupt();
            Thread.currentThread().interrupt();
        }
    }

    private interface SchedulableItem {
        long sequence();
        String deviceId();
        AnomalySeverity severity();
        Instant enqueuedAt();
    }

    private record WorkItem(long sequence, Anomaly anomaly, Instant detectedAt, Instant enqueuedAt,
                            long historyGeneration)
            implements SchedulableItem {
        @Override public String deviceId() { return anomaly.deviceId().toString(); }
        @Override public AnomalySeverity severity() { return anomaly.severity(); }
    }

    private record WorkSample(long sequence, String deviceId,
                              AnomalySeverity severity,
                              Instant enqueuedAt, double processingMillis,
                              double queueWaitMillis, Instant completedAt,
                              AnomalySchedulingAlgorithm algorithm, boolean successful) implements SchedulableItem {
    }

    private record SimulationMetrics(AnomalySchedulingAlgorithm algorithm, long sampleCount,
                                     double averageWaitMillis, double p95WaitMillis,
                                     double criticalP95WaitMillis, double warningP95WaitMillis,
                                     double throughputPerMinute) {
    }
}
