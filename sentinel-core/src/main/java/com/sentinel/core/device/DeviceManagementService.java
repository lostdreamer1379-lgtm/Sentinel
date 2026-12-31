package com.sentinel.core.device;

import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.RegisterSensorCommand;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorId;

import java.util.List;
import java.util.Objects;

/**
 * Application service orchestrating device registration, sensor
 * configuration, and lifecycle operations.
 *
 * <p>This class is intentionally framework-free, living in sentinel-core
 * alongside the domain model rather than in sentinel-backend. It depends
 * only on {@link DeviceRepository} — an interface, not a Spring Data JPA
 * repository — which is what lets it be unit tested with a hand-rolled
 * in-memory fake and zero Spring context (see
 * {@code DeviceManagementServiceTest}). sentinel-backend wires this class
 * as a Spring {@code @Bean} and layers transaction boundaries
 * ({@code @Transactional}) around its methods at the web/service seam; this
 * class itself has no opinion on transactions, which is correct — "is this
 * operation transactional" is an infrastructure concern, not a domain one.</p>
 *
 * <p>Every method here follows the same shape: load the aggregate, call a
 * domain method on it (which enforces its own invariants), save it back.
 * The service's own job is strictly orchestration — uniqueness checks that
 * span multiple aggregates (like device name uniqueness, which a single
 * {@code Device} instance cannot check about itself) and not-found
 * translation — while every single-aggregate invariant stays inside
 * {@link Device} and {@link Sensor} themselves.</p>
 */
public final class DeviceManagementService {

    private final DeviceRepository deviceRepository;

    public DeviceManagementService(DeviceRepository deviceRepository) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
    }

    /**
     * Registers a new device. Device name uniqueness is checked here,
     * rather than inside {@link Device#register}, because uniqueness is a
     * cross-aggregate invariant — a single {@code Device} instance has no
     * way to know about any other device in the system, so only something
     * with repository access (this service) can enforce it.
     */
    public Device registerDevice(RegisterDeviceCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (deviceRepository.existsByNameIgnoreCase(command.name())) {
            throw new InvalidDomainStateException("A device named '" + command.name() + "' already exists");
        }
        Device device = Device.register(
                command.name(), command.description(), command.deviceType(), command.location(), command.tags());
        return deviceRepository.save(device);
    }

    public Device getDevice(DeviceId id) {
        return findOrThrow(id);
    }

    public List<Device> listDevices() {
        return deviceRepository.findAll();
    }

    public List<Device> listActiveDevices() {
        return deviceRepository.findAllActive();
    }

    public Device renameDevice(DeviceId id, String newName) {
        Objects.requireNonNull(newName, "newName must not be null");
        if (!newName.isBlank() && deviceRepository.existsByNameIgnoreCase(newName)) {
            Device existing = findOrThrow(id);
            // Renaming a device to its own current name is a no-op, not a conflict.
            if (!existing.name().equalsIgnoreCase(newName)) {
                throw new InvalidDomainStateException("A device named '" + newName + "' already exists");
            }
        }
        Device device = findOrThrow(id);
        device.rename(newName);
        return deviceRepository.save(device);
    }

    public Device updateDeviceDetails(DeviceId id, String description, String location) {
        Device device = findOrThrow(id);
        device.updateDescription(description);
        device.updateLocation(location);
        return deviceRepository.save(device);
    }

    public Device addSensor(DeviceId deviceId, RegisterSensorCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Device device = findOrThrow(deviceId);
        Sensor sensor = Sensor.register(deviceId, command.name(), command.metricType(), command.unit(),
                command.dataType(), command.minimumValue(), command.maximumValue(),
                command.warningThreshold(), command.criticalThreshold());
        device.addSensor(sensor);
        return deviceRepository.save(device);
    }

    public Device removeSensor(DeviceId deviceId, SensorId sensorId) {
        Device device = findOrThrow(deviceId);
        device.removeSensor(sensorId);
        return deviceRepository.save(device);
    }

    public Device enableDevice(DeviceId id) {
        Device device = findOrThrow(id);
        device.enable();
        return deviceRepository.save(device);
    }

    public Device disableDevice(DeviceId id) {
        Device device = findOrThrow(id);
        device.disable();
        return deviceRepository.save(device);
    }

    public Device archiveDevice(DeviceId id) {
        Device device = findOrThrow(id);
        device.archive();
        return deviceRepository.save(device);
    }

    private Device findOrThrow(DeviceId id) {
        return deviceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Device", id));
    }
}
