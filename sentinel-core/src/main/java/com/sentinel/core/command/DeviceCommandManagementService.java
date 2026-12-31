package com.sentinel.core.command;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.EntityNotFoundException;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class DeviceCommandManagementService {
    private final DeviceCommandRepository repository;

    public DeviceCommandManagementService(DeviceCommandRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    public DeviceCommand submit(DeviceId deviceId, DeviceCommandType type, Map<String, String> parameters) {
        return repository.save(DeviceCommand.submit(deviceId, type, parameters));
    }

    public DeviceCommand get(DeviceCommandId id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("DeviceCommand", id));
    }

    public List<DeviceCommand> listForDevice(DeviceId deviceId) {
        return repository.findByDeviceId(deviceId);
    }

    public List<DeviceCommand> listAll() {
        return repository.findAll();
    }

    public DeviceCommand markExecuted(DeviceCommandId id, String response, java.time.Instant at) {
        DeviceCommand command = get(id);
        command.markExecuted(response, at);
        return repository.save(command);
    }

    public DeviceCommand markFailed(DeviceCommandId id, String reason, java.time.Instant at) {
        DeviceCommand command = get(id);
        command.markFailed(reason, at);
        return repository.save(command);
    }

    public DeviceCommand markTimedOut(DeviceCommandId id, java.time.Instant at) {
        DeviceCommand command = get(id);
        command.markTimedOut(at);
        return repository.save(command);
    }
}
