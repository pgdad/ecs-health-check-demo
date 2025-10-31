package com.demo.ecshealthcheck.health;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Simulated database health indicator.
 * Simulates database connectivity checks with configurable behavior from AppConfig.
 * Can be enabled/disabled and configured to simulate failures.
 */
@Component("databaseHealth")
public class SimulatedDatabaseHealthIndicator implements HealthIndicator {

    private final AppConfigProperties appConfigProperties;
    private final EcsMetadataService ecsMetadataService;
    private final Random random = new Random();

    public SimulatedDatabaseHealthIndicator(AppConfigProperties appConfigProperties,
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

        // Check if database health check is enabled in AppConfig
        if (!appConfigProperties.isDatabaseHealthEnabled()) {
            return Health.unknown()
                    .withDetail("database", "disabled")
                    .withDetail("reason", "Database health check disabled via AppConfig")
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Simulate random failures if configured
        if (appConfigProperties.isSimulateFailure() &&
            random.nextDouble() < appConfigProperties.getFailureRate()) {
            return Health.down()
                    .withDetail("database", "connection_failed")
                    .withDetail("reason", "Simulated database connection failure")
                    .withDetail("failureRate", appConfigProperties.getFailureRate())
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Normal healthy response
        Health.Builder builder = Health.up()
                .withDetail("database", "connected")
                .withDetail("connectionPool", "active")
                .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                .withDetail("configurationSource", appConfigProperties.getConfigurationSource());

        return builder.build();
    }
}
