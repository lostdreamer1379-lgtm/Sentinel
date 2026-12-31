package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyQuery;
import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class AnomalyQueryService {

    private final AnomalyRepository repository;
    private final AnomalyDetectionProperties properties;

    AnomalyQueryService(AnomalyRepository repository, AnomalyDetectionProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public List<Anomaly> list(DeviceId deviceId, AnomalySeverity severity, Boolean active) {
        return repository.findAll(new AnomalyQuery(deviceId, severity, active));
    }

    public List<AnomalyRuleResponse> rules() {
        return AnomalyRuleResponse.from(properties);
    }
}
