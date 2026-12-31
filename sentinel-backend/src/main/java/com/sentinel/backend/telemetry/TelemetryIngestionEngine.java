package com.sentinel.backend.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryProcessingResult;
import com.sentinel.core.telemetry.TelemetryProcessingService;
import com.sentinel.core.telemetry.TelemetrySource;
import com.sentinel.core.simulation.SimulationId;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class TelemetryIngestionEngine {
    public static final int QUEUE_CAPACITY = 10_000;
    private static final int WORKER_COUNT = 4;
    private static final int LATENCY_SAMPLE_LIMIT = 5_000;

    private final BlockingQueue<Submission> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    private final ExecutorService workers;
    private final TelemetryProcessingService processingService;

    private final AtomicLong submitted = new AtomicLong();
    private final AtomicLong processed = new AtomicLong();
    private final AtomicLong duplicate = new AtomicLong();
    private final AtomicLong rejected = new AtomicLong();
    private final AtomicLong backpressure = new AtomicLong();
    private final ConcurrentLinkedQueue<Long> latencyNanos = new ConcurrentLinkedQueue<>();

    public TelemetryIngestionEngine(TelemetryProcessingService processingService) {
        this.processingService = processingService;
        this.workers = Executors.newFixedThreadPool(WORKER_COUNT, runnable -> {
            Thread thread = new Thread(runnable, "sentinel-telemetry-worker");
            thread.setDaemon(true);
            return thread;
        });
        for (int i = 0; i < WORKER_COUNT; i++) {
            workers.execute(this::workerLoop);
        }
    }

    public TelemetryProcessingResult submitAndWait(DeviceId deviceId, SensorId sensorId, double value,
                                                   Instant eventTimestamp, Long sequenceNumber,
                                                   TelemetrySource source) {
        return submitAndWait(deviceId, sensorId, value, eventTimestamp, sequenceNumber, source, null);
    }

    public TelemetryProcessingResult submitAndWait(DeviceId deviceId, SensorId sensorId, double value,
                                                   Instant eventTimestamp, Long sequenceNumber,
                                                   TelemetrySource source, SimulationId simulationId) {
        Submission submission = new Submission(deviceId, sensorId, value, eventTimestamp,
                sequenceNumber, source, simulationId, new CompletableFuture<>());
        submitted.incrementAndGet();
        if (!queue.offer(submission)) {
            backpressure.incrementAndGet();
            rejected.incrementAndGet();
            return new TelemetryProcessingResult.Rejected("Telemetry queue saturated");
        }
        try {
            return submission.result().get(2, TimeUnit.SECONDS);
        } catch (Exception ex) {
            rejected.incrementAndGet();
            return new TelemetryProcessingResult.Rejected("Telemetry processing timed out");
        }
    }

    private void workerLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Submission submission = queue.take();
                long start = System.nanoTime();
                try {
                    TelemetryProcessingResult result = processingService.process(
                            submission.deviceId(), submission.sensorId(), submission.value(),
                            submission.eventTimestamp(), submission.sequenceNumber(),
                            submission.source(), submission.simulationId());
                    recordLatency(System.nanoTime() - start);
                    recordOutcome(result);
                    submission.result().complete(result);
                } catch (Throwable t) {
                    rejected.incrementAndGet();
                    submission.result().complete(
                            new TelemetryProcessingResult.Rejected("Telemetry worker failure: "
                                    + t.getClass().getSimpleName()));
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (Throwable t) {
                rejected.incrementAndGet();
            }
        }
    }

    private void recordOutcome(TelemetryProcessingResult result) {
        if (result instanceof TelemetryProcessingResult.Accepted
                || result instanceof TelemetryProcessingResult.AcceptedOutOfOrder) {
            processed.incrementAndGet();
        } else if (result instanceof TelemetryProcessingResult.Duplicate) {
            duplicate.incrementAndGet();
        } else {
            rejected.incrementAndGet();
        }
    }

    private void recordLatency(long nanos) {
        latencyNanos.offer(nanos);
        while (latencyNanos.size() > LATENCY_SAMPLE_LIMIT) {
            latencyNanos.poll();
        }
    }

    public ProcessingMetrics snapshot() {
        List<Long> samples = new ArrayList<>(latencyNanos);
        Collections.sort(samples);
        double averageMillis = samples.isEmpty()
                ? 0.0
                : samples.stream().mapToLong(Long::longValue).average().orElse(0.0) / 1_000_000.0;
        return new ProcessingMetrics(
                submitted.get(),
                processed.get(),
                duplicate.get(),
                rejected.get(),
                backpressure.get(),
                queue.size(),
                QUEUE_CAPACITY,
                WORKER_COUNT,
                roundMillis(averageMillis),
                percentileMillis(samples, 95),
                percentileMillis(samples, 99));
    }

    private double percentileMillis(List<Long> sorted, int percentile) {
        if (sorted.isEmpty()) return 0.0;
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        index = Math.max(0, Math.min(sorted.size() - 1, index));
        return roundMillis(sorted.get(index) / 1_000_000.0);
    }

    private double roundMillis(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    @PreDestroy
    public void shutdown() {
        workers.shutdownNow();
        try {
            if (!workers.awaitTermination(10, TimeUnit.SECONDS)) {
                workers.shutdownNow();
            }
        } catch (InterruptedException ex) {
            workers.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public record ProcessingMetrics(
            long submitted,
            long processed,
            long duplicate,
            long rejected,
            long backpressureRejected,
            int queueDepth,
            int queueCapacity,
            int workerCount,
            double averageLatencyMillis,
            double p95LatencyMillis,
            double p99LatencyMillis) {
    }

    private record Submission(
            DeviceId deviceId,
            SensorId sensorId,
            double value,
            Instant eventTimestamp,
            Long sequenceNumber,
            TelemetrySource source,
            SimulationId simulationId,
            CompletableFuture<TelemetryProcessingResult> result) {
    }
}
