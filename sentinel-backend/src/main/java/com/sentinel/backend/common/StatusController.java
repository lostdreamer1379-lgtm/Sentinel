package com.sentinel.backend.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Minimal, real API endpoint that exists from Phase 1 onward so the
 * frontend shell has something genuine to call rather than mock data.
 * Per the product brief's Phase 1 rule ("Do not fill unfinished pages with
 * fake operational data"), this is intentionally the only live data source
 * the Phase 1 dashboard uses — every other dashboard metric is left as an
 * explicit empty state until Phase 2 onward delivers real device and
 * telemetry data to back it.
 */
@RestController
@RequestMapping("/api/v1/status")
public class StatusController {

    private static final String PRODUCT_NAME = "Sentinel";
    private static final String VERSION = "0.4.0";
    private static final String PHASE = "Phase 4 — Monitoring, Device Health and Dashboard";

    @GetMapping
    public PlatformStatusResponse status() {
        return new PlatformStatusResponse(PRODUCT_NAME, VERSION, PHASE, Instant.now());
    }
}
