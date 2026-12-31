package com.sentinel.backend.incident;

import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentQuery;
import com.sentinel.core.incident.IncidentSeverity;
import com.sentinel.core.incident.IncidentStatus;
import com.sentinel.core.device.DeviceId;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/incidents")
class IncidentController {

    private final TransactionalIncidentService service;

    IncidentController(TransactionalIncidentService service) {
        this.service = service;
    }

    @GetMapping
    public List<IncidentResponse> list(
            @RequestParam(name = "deviceId", required = false) String deviceId,
            @RequestParam(name = "severity", required = false) IncidentSeverity severity,
            @RequestParam(name = "status", required = false) IncidentStatus status) {
        DeviceId parsedDeviceId = deviceId == null ? null : DeviceId.fromString(deviceId);
        return service.list(new IncidentQuery(parsedDeviceId, severity, status)).stream()
                .map(IncidentResponse::from).toList();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearAll() {
        service.clearAll();
    }

    @GetMapping("/{id}")
    public IncidentResponse get(@PathVariable("id") String id) {
        return IncidentResponse.from(service.get(IncidentId.fromString(id)));
    }

    @PostMapping("/{id}/acknowledge")
    public IncidentResponse acknowledge(@PathVariable("id") String id,
                                         @Valid @RequestBody IncidentActionRequest request,
                                         @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.acknowledge(IncidentId.fromString(id), jwt.getSubject()));
    }

    @PostMapping("/{id}/investigate")
    public IncidentResponse investigate(@PathVariable("id") String id,
                                          @Valid @RequestBody IncidentActionRequest request,
                                          @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.investigate(IncidentId.fromString(id), jwt.getSubject()));
    }

    @PostMapping("/{id}/assign")
    public IncidentResponse assign(@PathVariable("id") String id,
                                    @Valid @RequestBody IncidentAssignmentRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.assign(IncidentId.fromString(id), jwt.getSubject(), request.assignee()));
    }

    @PostMapping("/{id}/comments")
    public IncidentResponse comment(@PathVariable("id") String id,
                                     @Valid @RequestBody IncidentCommentRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.comment(IncidentId.fromString(id), jwt.getSubject(), request.message()));
    }

    @PostMapping("/{id}/resolve")
    public IncidentResponse resolve(@PathVariable("id") String id,
                                     @Valid @RequestBody IncidentActionRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.resolve(IncidentId.fromString(id), jwt.getSubject(), request.note()));
    }

    @PostMapping("/{id}/reopen")
    public IncidentResponse reopen(@PathVariable("id") String id,
                                    @Valid @RequestBody IncidentActionRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return IncidentResponse.from(service.reopen(IncidentId.fromString(id), jwt.getSubject(), request.note()));
    }
}
