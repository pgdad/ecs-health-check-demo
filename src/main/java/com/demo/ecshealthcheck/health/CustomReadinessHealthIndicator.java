package com.demo.ecshealthcheck.health;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Custom health indicator for readiness probe.
 * Indicates if the application is ready to serve traffic.
 * Configuration is dynamically loaded from AWS AppConfig and can be AZ-specific.
 */
@Component("readinessProbe")
public class CustomReadinessHealthIndicator implements HealthIndicator {

    private final AppConfigProperties appConfigProperties;
    private final EcsMetadataService ecsMetadataService;
    private final Random random = new Random();

    public CustomReadinessHealthIndicator(AppConfigProperties appConfigProperties,
                                         EcsMetadataService ecsMetadataService) {
        this.appConfigProperties = appConfigProperties;
        this.ecsMetadataService = ecsMetadataService;
    }

    @Override
    public Health health() {
        // Apply configured response delay if any
        if (appConfigProperties.getResponseDelay() > 0) {
            try {
                Thread.sleep(appConfigProperties.getResponseDelay());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Check if readiness is enabled in AppConfig
        if (!appConfigProperties.isReadinessEnabled()) {
            return Health.down()
                    .withDetail("ready", false)
                    .withDetail("reason", "Readiness check disabled via AppConfig")
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Simulate random failures if configured
        if (appConfigProperties.isSimulateFailure() &&
            random.nextDouble() < appConfigProperties.getFailureRate()) {
            return Health.down()
                    .withDetail("ready", false)
                    .withDetail("reason", "Simulated failure")
                    .withDetail("failureRate", appConfigProperties.getFailureRate())
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Normal healthy response
        Health.Builder builder = Health.up()
                .withDetail("ready", true)
                .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                .withDetail("configurationSource", appConfigProperties.getConfigurationSource());

        // Add optional ECS metadata if available
        if (ecsMetadataService.getCluster() != null) {
            builder.withDetail("cluster", ecsMetadataService.getCluster());
        }
        if (ecsMetadataService.getTaskId() != null) {
            builder.withDetail("taskId", ecsMetadataService.getTaskId());
        }

        return builder.build();
    }
}
