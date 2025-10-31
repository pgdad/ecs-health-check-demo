package com.demo.ecshealthcheck.service;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.model.Scenario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.cloud.context.refresh.ContextRefresher;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScenarioServiceTest {

    @Mock
    private AppConfigProperties appConfigProperties;

    @Mock
    private ContextRefresher contextRefresher;

    private ScenarioService scenarioService;

    @BeforeEach
    void setUp() {
        scenarioService = new ScenarioService(appConfigProperties, contextRefresher);
    }

    @Test
    void testGetAllScenarios() {
        Map<String, Scenario> scenarios = scenarioService.getAllScenarios();

        assertNotNull(scenarios);
        assertEquals(10, scenarios.size());
        assertTrue(scenarios.containsKey("healthy"));
        assertTrue(scenarios.containsKey("degraded"));
        assertTrue(scenarios.containsKey("intermittent"));
        assertTrue(scenarios.containsKey("unstable"));
        assertTrue(scenarios.containsKey("slow"));
        assertTrue(scenarios.containsKey("very-slow"));
        assertTrue(scenarios.containsKey("unhealthy"));
        assertTrue(scenarios.containsKey("critical"));
        assertTrue(scenarios.containsKey("database-down"));
        assertTrue(scenarios.containsKey("external-service-down"));
    }

    @Test
    void testGetScenarioHealthy() {
        Scenario scenario = scenarioService.getScenario("healthy");

        assertNotNull(scenario);
        assertEquals("healthy", scenario.getName());
        assertTrue(scenario.isKeepaliveEnabled());
        assertTrue(scenario.isReadinessEnabled());
        assertTrue(scenario.isDatabaseHealthEnabled());
        assertTrue(scenario.isExternalServiceHealthEnabled());
        assertFalse(scenario.isSimulateFailure());
        assertEquals(0.0, scenario.getFailureRate());
        assertEquals(0, scenario.getResponseDelay());
    }

    @Test
    void testGetScenarioDegraded() {
        Scenario scenario = scenarioService.getScenario("degraded");

        assertNotNull(scenario);
        assertEquals("degraded", scenario.getName());
        assertTrue(scenario.isKeepaliveEnabled());
        assertTrue(scenario.isReadinessEnabled());
        assertTrue(scenario.isDatabaseHealthEnabled());
        assertFalse(scenario.isExternalServiceHealthEnabled()); // External service disabled
        assertFalse(scenario.isSimulateFailure());
        assertEquals(0.0, scenario.getFailureRate());
        assertEquals(0, scenario.getResponseDelay());
    }

    @Test
    void testGetScenarioIntermittent() {
        Scenario scenario = scenarioService.getScenario("intermittent");

        assertNotNull(scenario);
        assertEquals("intermittent", scenario.getName());
        assertTrue(scenario.isSimulateFailure());
        assertEquals(0.2, scenario.getFailureRate()); // 20% failure rate
    }

    @Test
    void testGetScenarioUnstable() {
        Scenario scenario = scenarioService.getScenario("unstable");

        assertNotNull(scenario);
        assertEquals("unstable", scenario.getName());
        assertTrue(scenario.isSimulateFailure());
        assertEquals(0.5, scenario.getFailureRate()); // 50% failure rate
    }

    @Test
    void testGetScenarioSlow() {
        Scenario scenario = scenarioService.getScenario("slow");

        assertNotNull(scenario);
        assertEquals("slow", scenario.getName());
        assertEquals(500, scenario.getResponseDelay()); // 500ms delay
        assertFalse(scenario.isSimulateFailure());
    }

    @Test
    void testGetScenarioVerySlow() {
        Scenario scenario = scenarioService.getScenario("very-slow");

        assertNotNull(scenario);
        assertEquals("very-slow", scenario.getName());
        assertEquals(2000, scenario.getResponseDelay()); // 2000ms delay
        assertFalse(scenario.isSimulateFailure());
    }

    @Test
    void testGetScenarioUnhealthy() {
        Scenario scenario = scenarioService.getScenario("unhealthy");

        assertNotNull(scenario);
        assertEquals("unhealthy", scenario.getName());
        assertFalse(scenario.isReadinessEnabled()); // Readiness disabled
        assertTrue(scenario.isSimulateFailure());
        assertEquals(1.0, scenario.getFailureRate()); // 100% failure rate
    }

    @Test
    void testGetScenarioCritical() {
        Scenario scenario = scenarioService.getScenario("critical");

        assertNotNull(scenario);
        assertEquals("critical", scenario.getName());
        assertFalse(scenario.isKeepaliveEnabled());
        assertFalse(scenario.isReadinessEnabled());
        assertFalse(scenario.isDatabaseHealthEnabled());
        assertFalse(scenario.isExternalServiceHealthEnabled());
        assertTrue(scenario.isSimulateFailure());
        assertEquals(1.0, scenario.getFailureRate());
    }

    @Test
    void testGetScenarioDatabaseDown() {
        Scenario scenario = scenarioService.getScenario("database-down");

        assertNotNull(scenario);
        assertEquals("database-down", scenario.getName());
        assertFalse(scenario.isDatabaseHealthEnabled()); // Database health fails
        assertTrue(scenario.isSimulateFailure());
        assertEquals(1.0, scenario.getFailureRate());
    }

    @Test
    void testGetScenarioExternalServiceDown() {
        Scenario scenario = scenarioService.getScenario("external-service-down");

        assertNotNull(scenario);
        assertEquals("external-service-down", scenario.getName());
        assertFalse(scenario.isExternalServiceHealthEnabled()); // External service fails
        assertTrue(scenario.isSimulateFailure());
        assertEquals(1.0, scenario.getFailureRate());
    }

    @Test
    void testGetScenarioUnknown() {
        Scenario scenario = scenarioService.getScenario("unknown-scenario");
        assertNull(scenario);
    }

    @Test
    void testApplyScenarioSuccess() {
        scenarioService.applyScenario("healthy");

        // Verify contextRefresher was called
        verify(contextRefresher, times(1)).refresh();
    }

    @Test
    void testApplyScenarioUnknown() {
        assertThrows(IllegalArgumentException.class, () -> {
            scenarioService.applyScenario("unknown-scenario");
        });

        // Verify contextRefresher was not called
        verify(contextRefresher, never()).refresh();
    }

    @Test
    void testApplyConfiguration() {
        Scenario customScenario = new Scenario(
                "custom", "Custom test scenario",
                true, false, true, false,
                true, 0.3, 1000
        );

        scenarioService.applyConfiguration(customScenario);

        // Verify contextRefresher was called
        verify(contextRefresher, times(1)).refresh();

        // Verify system properties were set
        assertEquals("true", System.getProperty("health.keepaliveEnabled"));
        assertEquals("false", System.getProperty("health.readinessEnabled"));
        assertEquals("true", System.getProperty("health.databaseHealthEnabled"));
        assertEquals("false", System.getProperty("health.externalServiceHealthEnabled"));
        assertEquals("true", System.getProperty("health.simulateFailure"));
        assertEquals("0.3", System.getProperty("health.failureRate"));
        assertEquals("1000", System.getProperty("health.responseDelay"));
    }

    @Test
    void testReset() {
        scenarioService.reset();

        // Verify contextRefresher was called
        verify(contextRefresher, times(1)).refresh();

        // Verify healthy scenario was applied
        assertEquals("true", System.getProperty("health.keepaliveEnabled"));
        assertEquals("true", System.getProperty("health.readinessEnabled"));
        assertEquals("true", System.getProperty("health.databaseHealthEnabled"));
        assertEquals("true", System.getProperty("health.externalServiceHealthEnabled"));
        assertEquals("false", System.getProperty("health.simulateFailure"));
        assertEquals("0.0", System.getProperty("health.failureRate"));
        assertEquals("0", System.getProperty("health.responseDelay"));
    }
}
