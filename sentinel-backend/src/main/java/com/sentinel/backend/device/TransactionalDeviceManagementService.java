package com.sentinel.backend.device;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceManagementService;
import com.sentinel.core.device.RegisterDeviceCommand;
import com.sentinel.core.sensor.RegisterSensorCommand;
import com.sentinel.core.sensor.SensorId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Thin Spring-aware wrapper around the framework-free
 * {@link DeviceManagementService}, applying {@code @Transactional}
 * boundaries.
 *
 * <p>This is the seam mentioned in {@code DeviceManagementService}'s own
 * Javadoc: "is this operation transactional" is an infrastructure concern,
 * so it lives here, in sentinel-backend, rather than inside sentinel-core.
 * Each public method here does exactly one thing — delegate to the
 * framework-free service inside a transaction — so sentinel-core's
 * orchestration logic (uniqueness checks, not-found translation) stays
 * testable in total isolation from Spring, while still getting real
 * database transaction semantics in production. Read-only methods are
 * marked {@code readOnly = true}, which lets Hibernate skip dirty-checking
 * overhead for queries that will never write.</p>
 */
@Service
class TransactionalDeviceManagementService {

    private final DeviceManagementService delegate;

    TransactionalDeviceManagementService(JpaDeviceRepositoryAdapter repository) {
        this.delegate = new DeviceManagementService(repository);
    }

    @Transactional
    public Device registerDevice(RegisterDeviceCommand command) {
        return delegate.registerDevice(command);
    }

    @Transactional(readOnly = true)
    public Device getDevice(DeviceId id) {
        return delegate.getDevice(id);
    }

    @Transactional(readOnly = true)
    public List<Device> listDevices() {
        return delegate.listDevices();
    }

    @Transactional(readOnly = true)
    public List<Device> listActiveDevices() {
        return delegate.listActiveDevices();
    }

    @Transactional
    public Device renameDevice(DeviceId id, String newName) {
        return delegate.renameDevice(id, newName);
    }

    @Transactional
    public Device updateDeviceDetails(DeviceId id, String description, String location) {
        return delegate.updateDeviceDetails(id, description, location);
    }

    @Transactional
    public Device addSensor(DeviceId deviceId, RegisterSensorCommand command) {
        return delegate.addSensor(deviceId, command);
    }

    @Transactional
    public Device removeSensor(DeviceId deviceId, SensorId sensorId) {
        return delegate.removeSensor(deviceId, sensorId);
    }

    @Transactional
    public Device enableDevice(DeviceId id) {
        return delegate.enableDevice(id);
    }

    @Transactional
    public Device disableDevice(DeviceId id) {
        return delegate.disableDevice(id);
    }

    @Transactional
    public Device archiveDevice(DeviceId id) {
        return delegate.archiveDevice(id);
    }
}
