package com.sentinel.core.command;

import com.sentinel.core.device.DeviceId;

import java.util.List;
import java.util.Optional;

public interface DeviceCommandRepository {
    DeviceCommand save(DeviceCommand command);
    Optional<DeviceCommand> findById(DeviceCommandId id);
    List<DeviceCommand> findByDeviceId(DeviceId deviceId);
    List<DeviceCommand> findAll();
}
