package com.sentinel.backend.incident;

import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentManagementService;
import com.sentinel.core.incident.IncidentQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
class TransactionalIncidentService {

    private final IncidentManagementService delegate;

    TransactionalIncidentService(IncidentManagementService delegate) {
        this.delegate = delegate;
    }

    @Transactional(readOnly = true)
    public List<Incident> list(IncidentQuery query) {
        return delegate.listIncidents(query);
    }

    @Transactional
    public void clearAll() {
        delegate.deleteAllIncidents();
    }

    @Transactional(readOnly = true)
    public Incident get(IncidentId id) {
        return delegate.getIncident(id);
    }

    @Transactional
    public Incident acknowledge(IncidentId id, String actor) {
        return delegate.acknowledge(id, actor, Instant.now());
    }

    @Transactional
    public Incident investigate(IncidentId id, String actor) {
        return delegate.investigate(id, actor, Instant.now());
    }

    @Transactional
    public Incident assign(IncidentId id, String actor, String assignee) {
        return delegate.assign(id, actor, assignee, Instant.now());
    }

    @Transactional
    public Incident comment(IncidentId id, String author, String message) {
        return delegate.addComment(id, author, message, Instant.now());
    }

    @Transactional
    public Incident resolve(IncidentId id, String actor, String note) {
        return delegate.resolve(id, actor, note, Instant.now());
    }

    @Transactional
    public Incident reopen(IncidentId id, String actor, String note) {
        return delegate.reopen(id, actor, note, Instant.now());
    }
}
