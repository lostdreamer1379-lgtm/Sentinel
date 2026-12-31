package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommand;
import com.sentinel.core.command.DeviceCommandId;
import com.sentinel.core.command.DeviceCommandManagementService;
import com.sentinel.core.command.DeviceCommandType;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.exception.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
class TransactionalDeviceCommandService {
    private final DeviceCommandManagementService delegate;
    private final DeviceRepository deviceRepository;

    TransactionalDeviceCommandService(JpaDeviceCommandRepositoryAdapter repository,
                                      DeviceRepository deviceRepository) {
        this.delegate = new DeviceCommandManagementService(repository);
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public DeviceCommand submit(DeviceId deviceId, DeviceCommandType type, Map<String, String> parameters) {
        if (deviceRepository.findById(deviceId).isEmpty()) {
            throw new EntityNotFoundException("Device", deviceId);
        }
        return delegate.submit(deviceId, type, parameters);
    }

    @Transactional(readOnly = true)
    public DeviceCommand get(DeviceCommandId id) {
        return delegate.get(id);
    }

    @Transactional(readOnly = true)
    public List<DeviceCommand> listForDevice(DeviceId deviceId) {
        return delegate.listForDevice(deviceId);
    }

    @Transactional(readOnly = true)
    public List<DeviceCommand> listAll() {
        return delegate.listAll();
    }

    @Transactional
    public DeviceCommand executed(DeviceCommandId id, String response) {
        return delegate.markExecuted(id, response, Instant.now());
    }

    @Transactional
    public DeviceCommand failed(DeviceCommandId id, String reason) {
        return delegate.markFailed(id, reason, Instant.now());
    }

    @Transactional
    public DeviceCommand timedOut(DeviceCommandId id) {
        return delegate.markTimedOut(id, Instant.now());
    }
}
