package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommandType;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record SubmitDeviceCommandRequest(
        @NotNull DeviceCommandType commandType,
        Map<String, String> parameters
) {
}
