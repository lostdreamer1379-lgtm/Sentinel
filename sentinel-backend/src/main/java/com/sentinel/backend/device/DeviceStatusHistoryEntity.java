package com.sentinel.backend.device;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "device_status_history")
class DeviceStatusHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private String status;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected DeviceStatusHistoryEntity() {
    }

    DeviceStatusHistoryEntity(UUID deviceId, DeviceStatusJpa status, Instant changedAt) {
        this.deviceId = deviceId;
        this.status = status.name();
        this.changedAt = changedAt;
    }
}
