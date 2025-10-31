package com.demo.ecshealthcheck.health;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Simulated external service health indicator.
 * Simulates external service connectivity checks with configurable behavior from AppConfig.
 * Can be enabled/disabled and configured to simulate failures.
 */
@Component("externalServiceHealth")
public class SimulatedExternalServiceHealthIndicator implements HealthIndicator {

    private final AppConfigProperties appConfigProperties;
    private final EcsMetadataService ecsMetadataService;
    private final Random random = new Random();

    public SimulatedExternalServiceHealthIndicator(AppConfigProperties appConfigProperties,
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

        // Check if external service health check is enabled in AppConfig
        if (!appConfigProperties.isExternalServiceHealthEnabled()) {
            return Health.unknown()
                    .withDetail("externalService", "disabled")
                    .withDetail("reason", "External service health check disabled via AppConfig")
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Simulate random failures if configured
        if (appConfigProperties.isSimulateFailure() &&
            random.nextDouble() < appConfigProperties.getFailureRate()) {
            return Health.down()
                    .withDetail("externalService", "unreachable")
                    .withDetail("reason", "Simulated external service failure")
                    .withDetail("failureRate", appConfigProperties.getFailureRate())
                    .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                    .withDetail("configurationSource", appConfigProperties.getConfigurationSource())
                    .build();
        }

        // Normal healthy response
        Health.Builder builder = Health.up()
                .withDetail("externalService", "available")
                .withDetail("responseTime", "50ms")
                .withDetail("availabilityZone", ecsMetadataService.getAvailabilityZone())
                .withDetail("configurationSource", appConfigProperties.getConfigurationSource());

        return builder.build();
    }
}
