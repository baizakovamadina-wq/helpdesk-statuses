package com.example.helpdesk.analytics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {

    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return analytics.getOverview();
    }

    @GetMapping("/trends")
    public Object trends(
        @org.springframework.web.bind.annotation.RequestParam(
            defaultValue = "7"
        ) int days
    ) {
        if (days != 7 && days != 30 && days != 90) {
            return org.springframework.http.ResponseEntity
                .badRequest()
                .body(Map.of("message", "Days must be 7, 30 or 90"));
        }

        return analytics.getTrends(days);
    }
}
