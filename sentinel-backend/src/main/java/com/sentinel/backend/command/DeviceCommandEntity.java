package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommandStatus;
import com.sentinel.core.command.DeviceCommandType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "device_commands", indexes = {
        @Index(name = "idx_device_commands_device_created", columnList = "device_id,created_at"),
        @Index(name = "idx_device_commands_status_created", columnList = "status,created_at")
})
public class DeviceCommandEntity {
    @Id
    private UUID id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "command_type", nullable = false)
    private DeviceCommandType commandType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceCommandStatus status;

    @Column(name = "parameters_json", nullable = false, columnDefinition = "TEXT")
    private String parametersJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(columnDefinition = "TEXT")
    private String response;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    protected DeviceCommandEntity() {
    }

    public DeviceCommandEntity(UUID id, UUID deviceId, DeviceCommandType commandType,
                               DeviceCommandStatus status, String parametersJson, Instant createdAt,
                               Instant acceptedAt, Instant completedAt, String response,
                               String failureReason) {
        this.id = id;
        this.deviceId = deviceId;
        this.commandType = commandType;
        this.status = status;
        this.parametersJson = parametersJson;
        this.createdAt = createdAt;
        this.acceptedAt = acceptedAt;
        this.completedAt = completedAt;
        this.response = response;
        this.failureReason = failureReason;
    }

    public UUID getId() { return id; }
    public UUID getDeviceId() { return deviceId; }
    public DeviceCommandType getCommandType() { return commandType; }
    public DeviceCommandStatus getStatus() { return status; }
    public void setStatus(DeviceCommandStatus status) { this.status = status; }
    public String getParametersJson() { return parametersJson; }
    public void setParametersJson(String parametersJson) { this.parametersJson = parametersJson; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
