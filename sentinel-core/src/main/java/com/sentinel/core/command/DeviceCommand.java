package com.sentinel.core.command;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.InvalidDomainStateException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class DeviceCommand {
    private final DeviceCommandId id;
    private final DeviceId deviceId;
    private final DeviceCommandType type;
    private final Map<String, String> parameters;
    private final Instant createdAt;
    private DeviceCommandStatus status;
    private Instant acceptedAt;
    private Instant completedAt;
    private String response;
    private String failureReason;

    private DeviceCommand(DeviceCommandId id, DeviceId deviceId, DeviceCommandType type,
                          Map<String, String> parameters, Instant createdAt,
                          DeviceCommandStatus status, Instant acceptedAt, Instant completedAt,
                          String response, String failureReason) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.parameters = new LinkedHashMap<>(parameters == null ? Map.of() : parameters);
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.acceptedAt = acceptedAt;
        this.completedAt = completedAt;
        this.response = response;
        this.failureReason = failureReason;
    }

    public static DeviceCommand submit(DeviceId deviceId, DeviceCommandType type,
                                       Map<String, String> parameters) {
        Instant now = Instant.now();
        DeviceCommand command = new DeviceCommand(DeviceCommandId.generate(), deviceId, type, parameters,
                now, DeviceCommandStatus.ACCEPTED, now, null, null, null);
        command.validateForSubmission();
        return command;
    }

    public static DeviceCommand reconstruct(DeviceCommandId id, DeviceId deviceId, DeviceCommandType type,
                                             Map<String, String> parameters, Instant createdAt,
                                             DeviceCommandStatus status, Instant acceptedAt,
                                             Instant completedAt, String response, String failureReason) {
        return new DeviceCommand(id, deviceId, type, parameters, createdAt, status, acceptedAt,
                completedAt, response, failureReason);
    }

    private void validateForSubmission() {
        switch (type) {
            case CHANGE_REPORTING_INTERVAL -> requirePositiveParameter("intervalMillis");
            case ENABLE_SENSOR, DISABLE_SENSOR -> requireParameter("sensorId");
            case CHANGE_SIMULATION_SCENARIO -> requireParameter("scenarioType");
            default -> { }
        }
    }

    private void requireParameter(String name) {
        if (!parameters.containsKey(name) || parameters.get(name).isBlank()) {
            throw new InvalidDomainStateException("Command parameter '" + name + "' is required");
        }
    }

    private void requirePositiveParameter(String name) {
        requireParameter(name);
        try {
            long value = Long.parseLong(parameters.get(name));
            if (value < 100) {
                throw new InvalidDomainStateException("Command parameter 'intervalMillis' must be at least 100");
            }
        } catch (NumberFormatException ex) {
            throw new InvalidDomainStateException("Command parameter 'intervalMillis' must be an integer");
        }
    }

    public void markExecuted(String response, Instant at) {
        requireAccepted();
        this.status = DeviceCommandStatus.EXECUTED;
        this.response = requireText(response, "response");
        this.completedAt = at;
    }

    public void markFailed(String reason, Instant at) {
        requireAccepted();
        this.status = DeviceCommandStatus.FAILED;
        this.failureReason = requireText(reason, "failureReason");
        this.completedAt = at;
    }

    public void markTimedOut(Instant at) {
        requireAccepted();
        this.status = DeviceCommandStatus.TIMED_OUT;
        this.failureReason = "Command execution timed out";
        this.completedAt = at;
    }

    private void requireAccepted() {
        if (status != DeviceCommandStatus.ACCEPTED) {
            throw new InvalidDomainStateException("Only accepted commands can be completed");
        }
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidDomainStateException("Command " + field + " must not be blank");
        }
        return value;
    }

    public DeviceCommandId id() { return id; }
    public DeviceId deviceId() { return deviceId; }
    public DeviceCommandType type() { return type; }
    public Map<String, String> parameters() { return Map.copyOf(parameters); }
    public Instant createdAt() { return createdAt; }
    public DeviceCommandStatus status() { return status; }
    public Instant acceptedAt() { return acceptedAt; }
    public java.util.Optional<Instant> completedAt() { return java.util.Optional.ofNullable(completedAt); }
    public java.util.Optional<String> response() { return java.util.Optional.ofNullable(response); }
    public java.util.Optional<String> failureReason() { return java.util.Optional.ofNullable(failureReason); }
}
