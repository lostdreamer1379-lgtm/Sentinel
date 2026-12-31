package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommand;
import com.sentinel.core.command.DeviceCommandStatus;
import com.sentinel.core.command.DeviceCommandType;

import java.time.Instant;
import java.util.Map;

public record DeviceCommandResponse(
        String id,
        String deviceId,
        DeviceCommandType commandType,
        Map<String, String> parameters,
        Instant createdAt,
        DeviceCommandStatus status,
        Instant acceptedAt,
        Instant completedAt,
        String response,
        String failureReason
) {
    public static DeviceCommandResponse from(DeviceCommand command) {
        return new DeviceCommandResponse(
                command.id().toString(),
                command.deviceId().toString(),
                command.type(),
                command.parameters(),
                command.createdAt(),
                command.status(),
                command.acceptedAt(),
                command.completedAt().orElse(null),
                command.response().orElse(null),
                command.failureReason().orElse(null));
    }
}
