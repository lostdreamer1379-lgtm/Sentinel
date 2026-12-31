package com.sentinel.backend.analytics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
class AnalyticsController {
    private final AnalyticsService service;

    AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping
    AnalyticsResponse summary(@RequestParam(name = "window", defaultValue = "7d") String window,
                              @RequestParam(name = "anomalyPage", defaultValue = "0") int anomalyPage) {
        return service.summarize(window, anomalyPage);
    }
}
