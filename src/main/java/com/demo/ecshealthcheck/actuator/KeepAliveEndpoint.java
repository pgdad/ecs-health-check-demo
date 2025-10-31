package com.demo.ecshealthcheck.actuator;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Custom Spring Boot Actuator endpoint for keepalive checks.
 * This endpoint is used by the container health check.
 * Configuration is dynamically loaded from AWS AppConfig and can be AZ-specific.
 */
@Component
@Endpoint(id = "keepalive")
public class KeepAliveEndpoint {

    private final Instant startTime = Instant.now();
    private final AppConfigProperties appConfigProperties;
    private final EcsMetadataService ecsMetadataService;
    private final Random random = new Random();

    public KeepAliveEndpoint(AppConfigProperties appConfigProperties,
                            EcsMetadataService ecsMetadataService) {
        this.appConfigProperties = appConfigProperties;
        this.ecsMetadataService = ecsMetadataService;
    }

    @ReadOperation
    public Map<String, Object> keepAlive() {
        // Apply configured response delay if any
        if (appConfigProperties.getResponseDelay() > 0) {
            try {
                Thread.sleep(appConfigProperties.getResponseDelay());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        Map<String, Object> response = new HashMap<>();

        // Check if keepalive is enabled in AppConfig
        boolean isEnabled = appConfigProperties.isKeepaliveEnabled();

        // Simulate random failures if configured
        boolean simulatedFailure = appConfigProperties.isSimulateFailure() &&
                                   random.nextDouble() < appConfigProperties.getFailureRate();

        if (!isEnabled || simulatedFailure) {
            response.put("status", "DOWN");
            Map<String, Object> details = new HashMap<>();
            details.put("enabled", isEnabled);
            details.put("reason", !isEnabled ? "Keepalive disabled via AppConfig" : "Simulated failure");
            details.put("availabilityZone", ecsMetadataService.getAvailabilityZone());
            details.put("configurationSource", appConfigProperties.getConfigurationSource());
            if (simulatedFailure) {
                details.put("failureRate", appConfigProperties.getFailureRate());
            }
            response.put("details", details);
            return response;
        }

        // Normal healthy response
        response.put("status", "UP");
        Map<String, Object> details = new HashMap<>();
        details.put("enabled", true);
        details.put("uptime", formatUptime(Duration.between(startTime, Instant.now())));
        details.put("timestamp", Instant.now().toString());
        details.put("availabilityZone", ecsMetadataService.getAvailabilityZone());
        details.put("configurationSource", appConfigProperties.getConfigurationSource());

        // Add optional ECS metadata if available
        if (ecsMetadataService.getCluster() != null) {
            details.put("cluster", ecsMetadataService.getCluster());
        }
        if (ecsMetadataService.getTaskId() != null) {
            details.put("taskId", ecsMetadataService.getTaskId());
        }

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
