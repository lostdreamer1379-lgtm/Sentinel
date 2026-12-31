package com.sentinel.backend.security;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-events")
class AuditEventController {
    private final AuditEventService service;

    AuditEventController(AuditEventService service) {
        this.service = service;
    }

    @GetMapping
    List<AuditEventResponse> latest(@RequestParam(name = "limit", defaultValue = "50") int limit) {
        return service.latest(limit);
    }
}
