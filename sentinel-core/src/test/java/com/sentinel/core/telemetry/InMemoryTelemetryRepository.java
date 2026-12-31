package com.sentinel.core.telemetry;

import com.sentinel.core.sensor.SensorId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Hand-rolled in-memory fake for {@link TelemetryRepository}, used only in
 * tests — same rationale as {@code InMemoryDeviceRepository} in the device
 * package: lets {@code TelemetryProcessingServiceTest} exercise real
 * pipeline logic (duplicate detection, out-of-order detection) with no
 * database and no mocking framework.
 */
final class InMemoryTelemetryRepository implements TelemetryRepository {

    private final List<TelemetryEvent> events = new ArrayList<>();

    @Override
    public TelemetryEvent save(TelemetryEvent event) {
        events.add(event);
        return event;
    }

    @Override
    public TelemetryPage query(TelemetryQuery query) {
        List<TelemetryEvent> filtered = events.stream()
                .filter(e -> query.deviceId() == null || e.deviceId().equals(query.deviceId()))
                .filter(e -> query.sensorId() == null || e.sensorId().equals(query.sensorId()))
                .sorted(Comparator.comparing(TelemetryEvent::eventTimestamp).reversed())
                .toList();
        int from = Math.min(query.page() * query.pageSize(), filtered.size());
        int to = Math.min(from + query.pageSize(), filtered.size());
        return new TelemetryPage(filtered.subList(from, to), filtered.size(), query.page(), query.pageSize());
    }

    @Override
    public Optional<TelemetryEvent> findLatestForSensor(SensorId sensorId) {
        return events.stream()
                .filter(e -> e.sensorId().equals(sensorId))
                .max(Comparator.comparing(TelemetryEvent::eventTimestamp));
    }

    @Override
    public boolean existsDuplicate(TelemetryEvent candidate) {
        return events.stream().anyMatch(e ->
                e.deviceId().equals(candidate.deviceId())
                        && e.sensorId().equals(candidate.sensorId())
                        && e.eventTimestamp().equals(candidate.eventTimestamp())
                        && e.sequenceNumber().equals(candidate.sequenceNumber()));
    }

    @Override
    public TelemetryAggregate aggregate(SensorId sensorId, Instant windowStart, Instant windowEnd) {
        List<TelemetryEvent> inWindow = events.stream()
                .filter(e -> e.sensorId().equals(sensorId))
                .filter(e -> !e.eventTimestamp().isBefore(windowStart) && !e.eventTimestamp().isAfter(windowEnd))
                .toList();
        if (inWindow.isEmpty()) {
            return TelemetryAggregate.empty(sensorId, windowStart, windowEnd);
        }
        double min = inWindow.stream().mapToDouble(TelemetryEvent::value).min().orElseThrow();
        double max = inWindow.stream().mapToDouble(TelemetryEvent::value).max().orElseThrow();
        double avg = inWindow.stream().mapToDouble(TelemetryEvent::value).average().orElseThrow();
        return new TelemetryAggregate(sensorId, windowStart, windowEnd, inWindow.size(), min, max, avg);
    }
}
