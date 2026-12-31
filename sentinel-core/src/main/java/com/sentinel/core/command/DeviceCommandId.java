package com.sentinel.core.command;

import java.util.Objects;
import java.util.UUID;

public record DeviceCommandId(UUID value) {
    public DeviceCommandId {
        Objects.requireNonNull(value, "value must not be null");
    }

    public static DeviceCommandId generate() {
        return new DeviceCommandId(UUID.randomUUID());
    }

    public static DeviceCommandId fromString(String value) {
        return new DeviceCommandId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
