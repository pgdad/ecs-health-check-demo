package com.demo.ecshealthcheck.service;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.model.Scenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Service for managing and applying pre-defined test scenarios.
 * Scenarios allow for easy simulation of different health check behaviors.
 */
@Service
public class ScenarioService {

    private static final Logger log = LoggerFactory.getLogger(ScenarioService.class);

    private final AppConfigProperties appConfigProperties;
    private final ContextRefresher contextRefresher;

    private final Map<String, Scenario> scenarios = new HashMap<>();

    public ScenarioService(AppConfigProperties appConfigProperties, ContextRefresher contextRefresher) {
        this.appConfigProperties = appConfigProperties;
        this.contextRefresher = contextRefresher;
        initializeScenarios();
    }

    /**
     * Initialize pre-defined test scenarios.
     */
    private void initializeScenarios() {
        // Healthy - All systems operational
        scenarios.put("healthy", new Scenario(
                "healthy",
                "All health checks pass, no failures, no delays",
                true, true, true, true,
                false, 0.0, 0
        ));

        // Degraded - Some checks disabled
        scenarios.put("degraded", new Scenario(
                "degraded",
                "External service health check disabled",
                true, true, true, false,
                false, 0.0, 0
        ));

        // Intermittent Failures - Random failures at 20%
        scenarios.put("intermittent", new Scenario(
                "intermittent",
                "20% random failure rate on all checks",
                true, true, true, true,
                true, 0.2, 0
        ));

        // High Failure Rate - 50% failures
        scenarios.put("unstable", new Scenario(
                "unstable",
                "50% random failure rate, simulating unstable system",
                true, true, true, true,
                true, 0.5, 0
        ));

        // Slow Response - Increased latency
        scenarios.put("slow", new Scenario(
                "slow",
                "500ms response delay on all health checks",
                true, true, true, true,
                false, 0.0, 500
        ));

        // Very Slow Response - High latency
        scenarios.put("very-slow", new Scenario(
                "very-slow",
                "2000ms response delay on all health checks",
                true, true, true, true,
                false, 0.0, 2000
        ));

        // Unhealthy - Readiness check fails
        scenarios.put("unhealthy", new Scenario(
                "unhealthy",
                "Readiness check disabled, 100% failure rate",
                true, false, false, false,
                true, 1.0, 0
        ));

        // Critical - Everything fails
        scenarios.put("critical", new Scenario(
                "critical",
                "All checks disabled or failing",
                false, false, false, false,
                true, 1.0, 0
        ));

        // Database Issue - Database health fails
        scenarios.put("database-down", new Scenario(
                "database-down",
                "Database health check fails",
                true, true, false, true,
                true, 1.0, 0
        ));

        // External Service Issue
        scenarios.put("external-service-down", new Scenario(
                "external-service-down",
                "External service health check fails",
                true, true, true, false,
                true, 1.0, 0
        ));

        log.info("Initialized {} pre-defined scenarios", scenarios.size());
    }

    /**
     * Get all available scenarios.
     */
    public Map<String, Scenario> getAllScenarios() {
        return new HashMap<>(scenarios);
    }

    /**
     * Get a specific scenario by name.
     */
    public Scenario getScenario(String name) {
        return scenarios.get(name);
    }

    /**
     * Apply a scenario by name.
     */
    public void applyScenario(String scenarioName) {
        Scenario scenario = scenarios.get(scenarioName);
        if (scenario == null) {
            throw new IllegalArgumentException("Unknown scenario: " + scenarioName);
        }

        log.info("Applying scenario: {} - {}", scenario.getName(), scenario.getDescription());
        applyConfiguration(scenario);
    }

    /**
     * Apply custom configuration directly.
     */
    public void applyConfiguration(Scenario scenario) {
        // Update system properties to override AppConfig
        System.setProperty("health.keepaliveEnabled", String.valueOf(scenario.isKeepaliveEnabled()));
        System.setProperty("health.readinessEnabled", String.valueOf(scenario.isReadinessEnabled()));
        System.setProperty("health.databaseHealthEnabled", String.valueOf(scenario.isDatabaseHealthEnabled()));
        System.setProperty("health.externalServiceHealthEnabled", String.valueOf(scenario.isExternalServiceHealthEnabled()));
        System.setProperty("health.simulateFailure", String.valueOf(scenario.isSimulateFailure()));
        System.setProperty("health.failureRate", String.valueOf(scenario.getFailureRate()));
        System.setProperty("health.responseDelay", String.valueOf(scenario.getResponseDelay()));

        // Refresh Spring context to apply changes
        contextRefresher.refresh();

        log.info("Configuration applied: keepalive={}, readiness={}, database={}, external={}, simulate={}, rate={}, delay={}",
                scenario.isKeepaliveEnabled(), scenario.isReadinessEnabled(),
                scenario.isDatabaseHealthEnabled(), scenario.isExternalServiceHealthEnabled(),
                scenario.isSimulateFailure(), scenario.getFailureRate(), scenario.getResponseDelay());
    }

    /**
     * Reset to healthy state.
     */
    public void reset() {
        log.info("Resetting to healthy scenario");
        applyScenario("healthy");
    }
}
