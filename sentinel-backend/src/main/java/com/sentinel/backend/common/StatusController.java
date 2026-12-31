package com.sentinel.backend.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Reports the running product version and implementation phase to clients.
 */
@RestController
@RequestMapping("/api/v1/status")
public class StatusController {

    private static final String PRODUCT_NAME = "Sentinel";
    private static final String VERSION = "0.8.0";
    private static final String PHASE = "Phase 8 — Final Audit, Testing, Documentation and Release";

    @GetMapping
    public PlatformStatusResponse status() {
        return new PlatformStatusResponse(PRODUCT_NAME, VERSION, PHASE, Instant.now());
    }
}
