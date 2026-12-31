package com.sentinel.backend.device;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * JPA persistence model for a {@code Device}, mapping onto the
 * {@code devices}/{@code device_tags} tables created by
 * {@code V1__init_devices_and_sensors.sql}.
 *
 * <p>This class is deliberately <strong>not</strong> the domain
 * {@code com.sentinel.core.device.Device} — it carries no domain
 * invariants, no behavior, and no validation of its own. It is a plain
 * record-shaped mapping of the database row, and its only job is to be
 * converted to/from the domain {@code Device} by {@link DeviceMapper}. This
 * separation is what keeps sentinel-core free of JPA annotations: domain
 * objects encapsulate business rules; entities encapsulate how a row looks
 * in Postgres. Conflating the two (annotating the domain class directly)
 * would force the domain model's shape to match Hibernate's requirements
 * (a no-arg constructor, mutable fields, proxyable methods) instead of
 * what the domain actually needs.</p>
 */
@Entity
@Table(name = "devices")
public class DeviceEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "device_type", nullable = false)
    private DeviceTypeJpa deviceType;

    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceStatusJpa status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "device_tags", joinColumns = @JoinColumn(name = "device_id"))
    @Column(name = "tag")
    private Set<String> tags = new HashSet<>();

    @OneToMany(mappedBy = "device", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<SensorEntity> sensors = new ArrayList<>();

    /** No-arg constructor required by JPA/Hibernate; not for application code to call directly. */
    protected DeviceEntity() {
    }

    public DeviceEntity(UUID id, String name, String description, DeviceTypeJpa deviceType, String location,
                         DeviceStatusJpa status, Instant createdAt, Instant updatedAt, Instant lastSeenAt,
                         Set<String> tags) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.deviceType = deviceType;
        this.location = location;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastSeenAt = lastSeenAt;
        this.tags = tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    public void replaceSensors(List<SensorEntity> newSensors) {
        this.sensors.clear();
        for (SensorEntity sensor : newSensors) {
            sensor.setDevice(this);
            this.sensors.add(sensor);
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public DeviceTypeJpa getDeviceType() {
        return deviceType;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public DeviceStatusJpa getStatus() {
        return status;
    }

    public void setStatus(DeviceStatusJpa status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags == null ? new HashSet<>() : new HashSet<>(tags);
    }

    public List<SensorEntity> getSensors() {
        return sensors;
    }
}
