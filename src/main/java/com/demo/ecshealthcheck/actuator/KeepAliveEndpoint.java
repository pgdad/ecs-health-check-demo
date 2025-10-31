package com.demo.ecshealthcheck.actuator;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Custom Spring Boot Actuator endpoint for keepalive checks.
 * This endpoint is used by the container health check.
 */
@Component
@Endpoint(id = "keepalive")
public class KeepAliveEndpoint {

    private final Instant startTime = Instant.now();

    @ReadOperation
    public Map<String, Object> keepAlive() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");

        Map<String, Object> details = new HashMap<>();
        details.put("enabled", true);
        details.put("uptime", formatUptime(Duration.between(startTime, Instant.now())));
        details.put("timestamp", Instant.now().toString());

        response.put("details", details);
        return response;
    }

    private String formatUptime(Duration duration) {
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        long seconds = duration.toSecondsPart();
        return String.format("%dh %dm %ds", hours, minutes, seconds);
    }
}
