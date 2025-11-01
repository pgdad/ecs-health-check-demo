package com.demo.ecshealthcheck.service;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

/**
 * Service that polls AWS AppConfig Agent (sidecar) every 30 seconds
 * and refreshes Spring Boot configuration using @RefreshScope.
 * <p>
 * Supports AZ-specific configuration with fallback to default.
 */
@Service
public class AppConfigService {

    private static final Logger log = LoggerFactory.getLogger(AppConfigService.class);

    private final WebClient webClient;
    private final ContextRefresher contextRefresher;
    private final AppConfigProperties appConfigProperties;
    private final ObjectMapper objectMapper;
    private final EcsMetadataService ecsMetadataService;

    // Store the latest raw configuration JSON from AppConfig
    private volatile String rawConfigJson;

    @Value("${appconfig.agent.url:http://localhost:2772}")
    private String appConfigAgentUrl;

    @Value("${appconfig.application:ecs-health-check-demo}")
    private String applicationName;

    @Value("${appconfig.environment:production}")
    private String environmentName;

    @Value("${appconfig.configuration:health-config}")
    private String configurationName;

    public AppConfigService(WebClient.Builder webClientBuilder,
                            ContextRefresher contextRefresher,
                            AppConfigProperties appConfigProperties,
                            ObjectMapper objectMapper,
                            EcsMetadataService ecsMetadataService) {
        this.webClient = webClientBuilder.build();
        this.contextRefresher = contextRefresher;
        this.appConfigProperties = appConfigProperties;
        this.objectMapper = objectMapper;
        this.ecsMetadataService = ecsMetadataService;
    }

    /**
     * Polls AppConfig Agent every 30 seconds and refreshes configuration.
     * Uses @Scheduled with fixed delay.
     */
    @Scheduled(fixedDelay = 30000, initialDelay = 5000)
    public void refreshConfiguration() {
        try {
            log.debug("Polling AppConfig Agent for configuration updates...");

            String url = String.format("%s/applications/%s/environments/%s/configurations/%s",
                    appConfigAgentUrl, applicationName, environmentName, configurationName);

            String configJson = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (configJson != null && !configJson.isEmpty()) {
                log.debug("Received configuration from AppConfig Agent: {}", configJson);

                // Store the raw configuration JSON
                this.rawConfigJson = configJson;

                // Get current AZ from ECS metadata
                String currentAz = ecsMetadataService.getAvailabilityZone();
                log.info("Current Availability Zone: {}", currentAz);

                // Parse and update properties with AZ-specific logic
                updatePropertiesForAz(configJson, currentAz);

                // Refresh Spring context to apply @RefreshScope changes
                contextRefresher.refresh();

                log.info("Configuration refreshed successfully from AppConfig");
                log.info("Current config (AZ: {}, Source: {}): {}",
                        currentAz, appConfigProperties.getConfigurationSource(), appConfigProperties);
            }

        } catch (Exception e) {
            log.error("Failed to refresh configuration from AppConfig Agent: {}", e.getMessage());
            // Continue using existing configuration
        }
    }

    /**
     * Update properties based on AZ-specific configuration with fallback to default.
     * <p>
     * Configuration structure:
     * {
     * "default": { ... },
     * "us-east-1a": { ... },
     * "us-east-1b": { ... }
     * }
     */
    private void updatePropertiesForAz(String configJson, String currentAz) throws Exception {
        JsonNode root = objectMapper.readTree(configJson);

        // Try to find AZ-specific configuration first
        JsonNode azConfig = null;
        String configSource = "default";

        if (root.has(currentAz)) {
            azConfig = root.get(currentAz);
            configSource = currentAz;
            log.info("Using AZ-specific configuration for: {}", currentAz);
        } else if (root.has("default")) {
            azConfig = root.get("default");
            configSource = "default";
            log.info("No AZ-specific configuration found for {}, using default", currentAz);
        } else {
            log.warn("No configuration found for AZ {} and no default configuration available", currentAz);
            return;
        }

        // Update system properties from the selected configuration
        if (azConfig != null) {
            if (azConfig.has("keepaliveEnabled")) {
                System.setProperty("health.keepaliveEnabled",
                        String.valueOf(azConfig.get("keepaliveEnabled").asBoolean()));
            }
            if (azConfig.has("readinessEnabled")) {
                System.setProperty("health.readinessEnabled",
                        String.valueOf(azConfig.get("readinessEnabled").asBoolean()));
            }
            if (azConfig.has("databaseHealthEnabled")) {
                System.setProperty("health.databaseHealthEnabled",
                        String.valueOf(azConfig.get("databaseHealthEnabled").asBoolean()));
            }
            if (azConfig.has("externalServiceHealthEnabled")) {
                System.setProperty("health.externalServiceHealthEnabled",
                        String.valueOf(azConfig.get("externalServiceHealthEnabled").asBoolean()));
            }
            if (azConfig.has("simulateFailure")) {
                System.setProperty("health.simulateFailure",
                        String.valueOf(azConfig.get("simulateFailure").asBoolean()));
            }
            if (azConfig.has("failureRate")) {
                System.setProperty("health.failureRate",
                        String.valueOf(azConfig.get("failureRate").asDouble()));
            }
            if (azConfig.has("responseDelay")) {
                System.setProperty("health.responseDelay",
                        String.valueOf(azConfig.get("responseDelay").asInt()));
            }
        }

        // Update metadata
        if (root.has("lastUpdated")) {
            System.setProperty("health.lastUpdated", root.get("lastUpdated").asText());
        }

        System.setProperty("health.configurationSource", configSource);
        System.setProperty("health.availabilityZone", currentAz);
    }

    /**
     * Manually trigger configuration refresh (for testing).
     */
    public void triggerRefresh() {
        refreshConfiguration();
    }

    /**
     * Get current configuration as JSON.
     */
    public Map<String, Object> getCurrentConfiguration() {
        return Map.of(
                "availabilityZone", appConfigProperties.getAvailabilityZone() != null ?
                        appConfigProperties.getAvailabilityZone() : ecsMetadataService.getAvailabilityZone(),
                "configurationSource", appConfigProperties.getConfigurationSource(),
                "keepaliveEnabled", appConfigProperties.isKeepaliveEnabled(),
                "readinessEnabled", appConfigProperties.isReadinessEnabled(),
                "databaseHealthEnabled", appConfigProperties.isDatabaseHealthEnabled(),
                "externalServiceHealthEnabled", appConfigProperties.isExternalServiceHealthEnabled(),
                "simulateFailure", appConfigProperties.isSimulateFailure(),
                "failureRate", appConfigProperties.getFailureRate(),
                "responseDelay", appConfigProperties.getResponseDelay(),
                "lastUpdated", appConfigProperties.getLastUpdated()
        );
    }

    /**
     * Get the raw configuration JSON from AppConfig as it was received from the agent.
     * This returns the complete unprocessed configuration including all AZ-specific configs.
     *
     * @return Raw JSON configuration string, or null if not yet fetched
     */
    public String getRawConfiguration() {
        return rawConfigJson;
    }
}
