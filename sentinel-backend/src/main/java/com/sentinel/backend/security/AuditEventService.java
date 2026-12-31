package com.sentinel.backend.security;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class AuditEventService {
    private final AuditEventRepository repository;

    AuditEventService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    void record(String actor, String action, String resource, String outcome) {
        repository.save(new AuditEventEntity(actor, action, resource, outcome));
    }

    @Transactional(readOnly = true)
    List<AuditEventResponse> latest(int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 200));
        return repository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, boundedLimit)).stream()
                .map(AuditEventResponse::from)
                .toList();
    }
}
