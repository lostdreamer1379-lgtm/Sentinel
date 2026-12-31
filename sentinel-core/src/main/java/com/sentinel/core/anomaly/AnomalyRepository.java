package com.sentinel.core.anomaly;

import com.sentinel.core.device.DeviceId;

import java.util.List;
import java.util.Optional;

public interface AnomalyRepository {

    Anomaly save(Anomaly anomaly);

    Optional<Anomaly> findById(AnomalyId id);

    Optional<Anomaly> findActiveByCorrelationKey(String correlationKey);

    List<Anomaly> findAll(AnomalyQuery query);

    List<Anomaly> findActiveByDevice(DeviceId deviceId);
}
