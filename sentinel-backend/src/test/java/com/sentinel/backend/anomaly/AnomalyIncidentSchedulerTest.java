package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyRule;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class AnomalyIncidentSchedulerTest {
    private TransactionalAnomalyIncidentWriter writer;
    private AnomalyIncidentScheduler scheduler;

    @BeforeEach
    void setUp() {
        writer = mock(TransactionalAnomalyIncidentWriter.class);
        scheduler = new AnomalyIncidentScheduler(writer);
        scheduler.start();
    }

    @AfterEach
    void tearDown() {
        scheduler.shutdown();
    }

    @Test
    void dispatchesIncomingAnomalyToTransactionalIncidentWriter() throws Exception {
        Instant detectedAt = Instant.now();
        DeviceId deviceId = DeviceId.generate();
        SensorId sensorId = SensorId.generate();
        Anomaly anomaly = Anomaly.open(
                Anomaly.correlationKey(deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION),
                deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION, AnomalySeverity.WARNING,
                36.0, "35.0", detectedAt, "Temperature crossed warning threshold", null);

        scheduler.dispatch(anomaly, detectedAt);

        verify(writer, timeout(2_000)).record(eq(anomaly), eq(detectedAt));
        awaitProcessed(1);
        assertThat(scheduler.snapshot().processed()).isEqualTo(1);
        assertThat(scheduler.snapshot().failed()).isZero();
        assertThat(scheduler.snapshot().algorithms()).hasSize(3);
        assertThat(scheduler.snapshot().activeAlgorithmMetrics().algorithm()).isEqualTo(AnomalySchedulingAlgorithm.FIFO);
        assertThat(scheduler.snapshot().activeAlgorithmMetrics().successfulSamples()).isEqualTo(1);
    }

    @Test
    void tracksActualSamplesForTheSelectedAlgorithm() throws Exception {
        scheduler.updateSelection(AnomalySchedulingMode.MANUAL, AnomalySchedulingAlgorithm.DEVICE_ROUND_ROBIN);
        Instant detectedAt = Instant.now();
        Anomaly anomaly = anomaly(DeviceId.generate(), detectedAt);

        scheduler.dispatch(anomaly, detectedAt);

        verify(writer, timeout(2_000)).record(eq(anomaly), eq(detectedAt));
        awaitProcessed(1);

        var metrics = scheduler.snapshot().activeAlgorithmMetrics();
        assertThat(metrics.algorithm()).isEqualTo(AnomalySchedulingAlgorithm.DEVICE_ROUND_ROBIN);
        assertThat(metrics.completedSamples()).isEqualTo(1);
        assertThat(metrics.successfulSamples()).isEqualTo(1);
    }

    @Test
    void roundRobinDispatchAlternatesDevicesWhenSeveralAnomaliesAreQueued() throws Exception {
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        AtomicBoolean firstCall = new AtomicBoolean(true);
        doAnswer(invocation -> {
            if (firstCall.compareAndSet(true, false)) {
                firstStarted.countDown();
                try {
                    releaseFirst.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
            return null;
        }).when(writer).record(any(Anomaly.class), any(Instant.class));

        scheduler.updateSelection(AnomalySchedulingMode.MANUAL, AnomalySchedulingAlgorithm.DEVICE_ROUND_ROBIN);
        Instant detectedAt = Instant.now();
        DeviceId firstDevice = DeviceId.generate();
        DeviceId otherDevice = DeviceId.generate();
        Anomaly first = anomaly(firstDevice, detectedAt);
        Anomaly nextSameDevice = anomaly(firstDevice, detectedAt.plusMillis(1));
        Anomaly nextOtherDevice = anomaly(otherDevice, detectedAt.plusMillis(2));

        scheduler.dispatch(first, detectedAt);
        assertThat(firstStarted.await(2, TimeUnit.SECONDS)).isTrue();
        scheduler.dispatch(nextSameDevice, detectedAt.plusMillis(1));
        scheduler.dispatch(nextOtherDevice, detectedAt.plusMillis(2));
        releaseFirst.countDown();

        var ordered = inOrder(writer);
        ordered.verify(writer, timeout(2_000)).record(eq(first), eq(detectedAt));
        ordered.verify(writer, timeout(2_000)).record(eq(nextOtherDevice), eq(detectedAt.plusMillis(2)));
        ordered.verify(writer, timeout(2_000)).record(eq(nextSameDevice), eq(detectedAt.plusMillis(1)));
        awaitProcessed(3);
    }

    @Test
    void manualSelectionPinsAlgorithmAndAutoModeCanBeRestored() {
        scheduler.updateSelection(AnomalySchedulingMode.MANUAL, AnomalySchedulingAlgorithm.SEVERITY_AGING);

        assertThat(scheduler.snapshot().mode()).isEqualTo(AnomalySchedulingMode.MANUAL);
        assertThat(scheduler.snapshot().selectedAlgorithm()).isEqualTo(AnomalySchedulingAlgorithm.SEVERITY_AGING);

        scheduler.updateSelection(AnomalySchedulingMode.AUTO, AnomalySchedulingAlgorithm.SEVERITY_AGING);

        assertThat(scheduler.snapshot().mode()).isEqualTo(AnomalySchedulingMode.AUTO);
        assertThat(scheduler.snapshot().selectedAlgorithm()).isEqualTo(AnomalySchedulingAlgorithm.SEVERITY_AGING);
    }

    private Anomaly anomaly(DeviceId deviceId, Instant detectedAt) {
        SensorId sensorId = SensorId.generate();
        return Anomaly.open(
                Anomaly.correlationKey(deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION),
                deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION, AnomalySeverity.WARNING,
                36.0, "35.0", detectedAt, "Temperature crossed warning threshold", null);
    }

    private void awaitProcessed(long expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (scheduler.snapshot().processed() < expected && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
    }
}
