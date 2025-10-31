package com.demo.ecshealthcheck.controller;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.model.Scenario;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import com.demo.ecshealthcheck.service.ScenarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST API controller for dynamically controlling health check behavior.
 * Provides endpoints for applying test scenarios and custom configurations.
 */
@RestController
@RequestMapping("/api/control")
public class ControlController {

    private static final Logger log = LoggerFactory.getLogger(ControlController.class);

    private final ScenarioService scenarioService;
    private final AppConfigProperties appConfigProperties;
    private final EcsMetadataService ecsMetadataService;

    public ControlController(ScenarioService scenarioService,
                           AppConfigProperties appConfigProperties,
                           EcsMetadataService ecsMetadataService) {
        this.scenarioService = scenarioService;
        this.appConfigProperties = appConfigProperties;
        this.ecsMetadataService = ecsMetadataService;
    }

    /**
     * List all available test scenarios.
     */
    @GetMapping("/scenarios")
    public ResponseEntity<Map<String, Object>> listScenarios() {
        log.info("Listing all available scenarios");

        Map<String, Object> response = new HashMap<>();
        response.put("scenarios", scenarioService.getAllScenarios());
        response.put("count", scenarioService.getAllScenarios().size());

        return ResponseEntity.ok(response);
    }

    /**
     * Apply a specific scenario by name.
     */
    @PostMapping("/scenario/{name}")
    public ResponseEntity<Map<String, Object>> applyScenario(@PathVariable String name) {
        log.info("Received request to apply scenario: {}", name);

        try {
            Scenario scenario = scenarioService.getScenario(name);
            if (scenario == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Unknown scenario: " + name);
                error.put("availableScenarios", scenarioService.getAllScenarios().keySet());
                return ResponseEntity.badRequest().body(error);
            }

            scenarioService.applyScenario(name);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Applied scenario: " + name);
            response.put("scenario", scenario);
            response.put("appliedAt", System.currentTimeMillis());
            response.put("availabilityZone", ecsMetadataService.getAvailabilityZone());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error applying scenario: {}", name, e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to apply scenario: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Reset to healthy state (apply healthy scenario).
     */
    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> reset() {
        log.info("Received request to reset to healthy state");

        try {
            scenarioService.reset();

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Reset to healthy scenario");
            response.put("scenario", scenarioService.getScenario("healthy"));
            response.put("resetAt", System.currentTimeMillis());
            response.put("availabilityZone", ecsMetadataService.getAvailabilityZone());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error resetting to healthy state", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to reset: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Apply custom configuration directly.
     */
    @PostMapping("/config")
    public ResponseEntity<Map<String, Object>> applyCustomConfig(@RequestBody Scenario customScenario) {
        log.info("Received request to apply custom configuration");

        try {
            // Validate the custom scenario
            if (customScenario == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Custom scenario configuration is required");
                return ResponseEntity.badRequest().body(error);
            }

            scenarioService.applyConfiguration(customScenario);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Applied custom configuration");
            response.put("configuration", customScenario);
            response.put("appliedAt", System.currentTimeMillis());
            response.put("availabilityZone", ecsMetadataService.getAvailabilityZone());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error applying custom configuration", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to apply configuration: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * Get current health check status and configuration.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        log.debug("Fetching current health check status");

        Map<String, Object> status = new HashMap<>();

        // Current configuration
        Map<String, Object> config = new HashMap<>();
        config.put("keepaliveEnabled", appConfigProperties.isKeepaliveEnabled());
        config.put("readinessEnabled", appConfigProperties.isReadinessEnabled());
        config.put("databaseHealthEnabled", appConfigProperties.isDatabaseHealthEnabled());
        config.put("externalServiceHealthEnabled", appConfigProperties.isExternalServiceHealthEnabled());
        config.put("simulateFailure", appConfigProperties.isSimulateFailure());
        config.put("failureRate", appConfigProperties.getFailureRate());
        config.put("responseDelay", appConfigProperties.getResponseDelay());
        config.put("configurationSource", appConfigProperties.getConfigurationSource());
        config.put("lastUpdated", appConfigProperties.getLastUpdated());

        status.put("configuration", config);

        // Environment information
        Map<String, Object> environment = new HashMap<>();
        environment.put("availabilityZone", ecsMetadataService.getAvailabilityZone());
        if (ecsMetadataService.getCluster() != null) {
            environment.put("cluster", ecsMetadataService.getCluster());
        }
        if (ecsMetadataService.getTaskId() != null) {
            environment.put("taskId", ecsMetadataService.getTaskId());
        }

        status.put("environment", environment);
        status.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(status);
    }
}
