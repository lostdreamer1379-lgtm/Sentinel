package com.sentinel.core.device;

import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Aggregate root representing a registered IoT device and the sensors
 * configured on it.
 *
 * <p>{@code Device} is the aggregate boundary: sensors are only ever added,
 * removed or queried through their owning {@code Device}, never persisted
 * or loaded independently by application code. This is "aggregate
 * boundaries" from Section 6 of the product brief made concrete — it means
 * an invariant like "a device cannot have two enabled sensors with the same
 * name" can be enforced in exactly one place ({@link #addSensor}) instead of
 * wherever a sensor happens to be created.</p>
 *
 * <p>Sensors are kept in a {@link LinkedHashMap} keyed by {@link SensorId}
 * rather than a {@link List}: registration order is worth preserving for
 * display, but lookups by ID (which the telemetry pipeline in Phase 3 does
 * constantly — "does sensor X belong to device Y?") need to be O(1) rather
 * than a linear scan.</p>
 */
public final class Device {

    private final DeviceId id;
    private String name;
    private String description;
    private DeviceType deviceType;
    private String location;
    private Set<String> tags;
    private DeviceStatus status;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant lastSeenAt;
    private final Map<SensorId, Sensor> sensors = new LinkedHashMap<>();

    private Device(DeviceId id, String name, String description, DeviceType deviceType, String location,
                    Set<String> tags, DeviceStatus status, Instant createdAt, Instant updatedAt, Instant lastSeenAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.deviceType = deviceType;
        this.location = location;
        this.tags = tags == null ? Collections.emptySet() : Set.copyOf(tags);
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastSeenAt = lastSeenAt;
    }

    /** Registers a brand-new device. This is the entry point the Phase 2 registration API calls. */
    public static Device register(String name, String description, DeviceType deviceType, String location,
                                   Set<String> tags) {
        Instant now = Instant.now();
        Device device = new Device(DeviceId.generate(), name, description, deviceType, location, tags,
                DeviceStatus.PENDING, now, now, null);
        device.validate();
        return device;
    }

    /** Reconstructs a {@code Device} from persisted state. Sensors are attached separately via {@link #attachSensor}. */
    public static Device reconstruct(DeviceId id, String name, String description, DeviceType deviceType,
                                      String location, Set<String> tags, DeviceStatus status, Instant createdAt,
                                      Instant updatedAt, Instant lastSeenAt) {
        Device device = new Device(id, name, description, deviceType, location, tags, status, createdAt,
                updatedAt, lastSeenAt);
        device.validate();
        return device;
    }

    private void validate() {
        if (name == null || name.isBlank()) {
            throw new InvalidDomainStateException("Device name must not be blank");
        }
        if (deviceType == null) {
            throw new InvalidDomainStateException("Device type must not be null");
        }
    }

    /**
     * Attaches an already-constructed sensor to this device during
     * rehydration from persistence. Not intended for registering new
     * sensors — use {@link #addSensor} for that, since it enforces the
     * uniqueness invariant that reconstruction (loading data already known
     * to have passed that check) does not need to repeat.
     */
    public void attachSensor(Sensor sensor) {
        Objects.requireNonNull(sensor, "sensor must not be null");
        if (!sensor.deviceId().equals(this.id)) {
            throw new InvalidDomainStateException(
                    "Sensor " + sensor.id() + " belongs to device " + sensor.deviceId() + ", not " + this.id);
        }
        sensors.put(sensor.id(), sensor);
    }

    /**
     * Registers a new sensor on this device, enforcing that no two enabled
     * sensors share the same name — a duplicate name would make the
     * dashboard and telemetry charts ambiguous about which reading belongs
     * to which sensor.
     */
    public Sensor addSensor(Sensor sensor) {
        Objects.requireNonNull(sensor, "sensor must not be null");
        if (!sensor.deviceId().equals(this.id)) {
            throw new InvalidDomainStateException(
                    "Cannot add sensor belonging to device " + sensor.deviceId() + " onto device " + this.id);
        }
        boolean duplicateName = sensors.values().stream()
                .anyMatch(existing -> existing.enabled() && existing.name().equalsIgnoreCase(sensor.name()));
        if (duplicateName) {
            throw new InvalidDomainStateException(
                    "Device " + this.id + " already has an enabled sensor named '" + sensor.name() + "'");
        }
        sensors.put(sensor.id(), sensor);
        touch();
        return sensor;
    }

    public Optional<Sensor> findSensor(SensorId sensorId) {
        return Optional.ofNullable(sensors.get(sensorId));
    }

    /** Returns an immutable snapshot of this device's sensors, in registration order. */
    public List<Sensor> sensors() {
        return List.copyOf(sensors.values());
    }

    public void removeSensor(SensorId sensorId) {
        if (sensors.remove(sensorId) == null) {
            throw new InvalidDomainStateException("Device " + this.id + " has no sensor " + sensorId);
        }
        touch();
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new InvalidDomainStateException("Device name must not be blank");
        }
        this.name = newName;
        touch();
    }

    public void updateDescription(String description) {
        this.description = description;
        touch();
    }

    public void updateLocation(String location) {
        this.location = location;
        touch();
    }

    public void updateTags(Set<String> tags) {
        this.tags = tags == null ? Collections.emptySet() : Set.copyOf(tags);
        touch();
    }

    /**
     * Records a successful telemetry heartbeat from this device, marking it
     * online if it was previously pending or offline. Enabled/archived
     * devices are exempt: receiving telemetry does not resurrect a device
     * an operator deliberately took out of service.
     */
    public void recordHeartbeat(Instant at) {
        this.lastSeenAt = at;
        if (status == DeviceStatus.PENDING || status == DeviceStatus.OFFLINE) {
            this.status = DeviceStatus.ONLINE;
        }
        touch();
    }

    /** Marks the device offline due to a missed heartbeat window. Called by the Phase 4 connectivity monitor. */
    public void markOffline() {
        if (status == DeviceStatus.ONLINE || status == DeviceStatus.PENDING) {
            this.status = DeviceStatus.OFFLINE;
            touch();
        }
    }

    public void enable() {
        requireTransitionAllowed(DeviceStatus.PENDING);
        this.status = DeviceStatus.PENDING;
        touch();
    }

    public void disable() {
        requireNotArchived();
        this.status = DeviceStatus.DISABLED;
        touch();
    }

    public void archive() {
        if (status == DeviceStatus.ARCHIVED) {
            throw new IllegalStateTransitionException("Device", status, DeviceStatus.ARCHIVED);
        }
        this.status = DeviceStatus.ARCHIVED;
        touch();
    }

    private void requireNotArchived() {
        if (status == DeviceStatus.ARCHIVED) {
            throw new IllegalStateTransitionException("Device", status, DeviceStatus.DISABLED);
        }
    }

    private void requireTransitionAllowed(DeviceStatus target) {
        if (status == DeviceStatus.ARCHIVED) {
            throw new IllegalStateTransitionException("Device", status, target);
        }
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    public DeviceId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public DeviceType deviceType() {
        return deviceType;
    }

    public String location() {
        return location;
    }

    public Set<String> tags() {
        return tags;
    }

    public DeviceStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public Optional<Instant> lastSeenAt() {
        return Optional.ofNullable(lastSeenAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Device device)) return false;
        return id.equals(device.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Device{id=" + id + ", name='" + name + "', status=" + status + ", sensors=" + sensors.size() + "}";
    }
}
