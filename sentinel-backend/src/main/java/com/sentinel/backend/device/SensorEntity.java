package com.sentinel.backend.device;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * JPA persistence model for a {@code Sensor}, mapping onto the
 * {@code sensors} table. See {@link DeviceEntity}'s Javadoc for why this is
 * a separate class from the domain {@code com.sentinel.core.sensor.Sensor}.
 */
@Entity
@Table(name = "sensors")
public class SensorEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private DeviceEntity device;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false)
    private MetricTypeJpa metricType;

    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false)
    private SensorDataTypeJpa dataType;

    @Column(name = "minimum_value")
    private Double minimumValue;

    @Column(name = "maximum_value")
    private Double maximumValue;

    @Column(name = "warning_threshold")
    private Double warningThreshold;

    @Column(name = "critical_threshold")
    private Double criticalThreshold;

    @Column(nullable = false)
    private boolean enabled;

    protected SensorEntity() {
    }

    public SensorEntity(UUID id, String name, MetricTypeJpa metricType, String unit, SensorDataTypeJpa dataType,
                         Double minimumValue, Double maximumValue, Double warningThreshold,
                         Double criticalThreshold, boolean enabled) {
        this.id = id;
        this.name = name;
        this.metricType = metricType;
        this.unit = unit;
        this.dataType = dataType;
        this.minimumValue = minimumValue;
        this.maximumValue = maximumValue;
        this.warningThreshold = warningThreshold;
        this.criticalThreshold = criticalThreshold;
        this.enabled = enabled;
    }

    void setDevice(DeviceEntity device) {
        this.device = device;
    }

    public UUID getId() {
        return id;
    }

    public DeviceEntity getDevice() {
        return device;
    }

    public String getName() {
        return name;
    }

    public MetricTypeJpa getMetricType() {
        return metricType;
    }

    public String getUnit() {
        return unit;
    }

    public SensorDataTypeJpa getDataType() {
        return dataType;
    }

    public Double getMinimumValue() {
        return minimumValue;
    }

    public Double getMaximumValue() {
        return maximumValue;
    }

    public Double getWarningThreshold() {
        return warningThreshold;
    }

    public Double getCriticalThreshold() {
        return criticalThreshold;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
