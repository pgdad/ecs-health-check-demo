package com.demo.ecshealthcheck.controller;

import com.demo.ecshealthcheck.service.AppConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API controller for AppConfig management.
 * Provides endpoints to view current configuration and trigger manual refresh.
 */
@RestController
@RequestMapping("/api/appconfig")
public class AppConfigController {

    private final AppConfigService appConfigService;

    public AppConfigController(AppConfigService appConfigService) {
        this.appConfigService = appConfigService;
    }

    /**
     * Get the current AppConfig configuration.
     * Returns the current state of all configuration properties including AZ information.
     *
     * @return Current configuration as JSON
     */
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentConfiguration() {
        Map<String, Object> config = appConfigService.getCurrentConfiguration();
        return ResponseEntity.ok(config);
    }

    /**
     * Manually trigger a configuration refresh from AppConfig Agent.
     * This is useful for testing or forcing an immediate update without waiting
     * for the next scheduled refresh cycle.
     *
     * @return Response indicating refresh was triggered
     */
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, String>> triggerRefresh() {
        appConfigService.triggerRefresh();
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Configuration refresh triggered"
        ));
    }

    /**
     * Get metadata about the AppConfig service.
     * Returns information about the refresh schedule and connection details.
     *
     * @return Metadata about AppConfig service
     */
    @GetMapping("/metadata")
    public ResponseEntity<Map<String, Object>> getMetadata() {
        Map<String, Object> metadata = Map.of(
                "refreshInterval", "30 seconds",
                "initialDelay", "5 seconds",
                "description", "Polls AWS AppConfig Agent for configuration updates",
                "endpoint", "AppConfig Agent sidecar (localhost:2772)",
                "features", Map.of(
                        "azSpecificConfig", "Enabled - Configuration can vary by Availability Zone",
                        "defaultFallback", "Enabled - Uses default config if AZ-specific not found",
                        "refreshScope", "Enabled - Live configuration updates without restart"
                )
        );
        return ResponseEntity.ok(metadata);
    }

    /**
     * Get the raw configuration JSON from AppConfig.
     * Returns the complete unprocessed configuration as received from AppConfig Agent,
     * including all AZ-specific configurations.
     *
     * @return Raw JSON configuration string
     */
    @GetMapping(value = "/raw", produces = "application/json")
    public ResponseEntity<String> getRawConfiguration() {
        String rawConfig = appConfigService.getRawConfiguration();
        if (rawConfig == null) {
            return ResponseEntity.ok("{\"error\":\"Configuration not yet loaded\"}");
        }
        return ResponseEntity.ok(rawConfig);
    }
}
