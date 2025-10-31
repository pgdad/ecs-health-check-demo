package com.demo.ecshealthcheck.controller;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.model.Scenario;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import com.demo.ecshealthcheck.service.ScenarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ControlControllerTest {

    @Mock
    private ScenarioService scenarioService;

    @Mock
    private AppConfigProperties appConfigProperties;

    @Mock
    private EcsMetadataService ecsMetadataService;

    private ControlController controlController;

    @BeforeEach
    void setUp() {
        controlController = new ControlController(scenarioService, appConfigProperties, ecsMetadataService);

        // Setup common mocks
        when(ecsMetadataService.getAvailabilityZone()).thenReturn("us-east-1a");
        when(ecsMetadataService.getCluster()).thenReturn("test-cluster");
        when(ecsMetadataService.getTaskId()).thenReturn("test-task-123");
    }

    @Test
    void testListScenarios() {
        Map<String, Scenario> mockScenarios = new HashMap<>();
        mockScenarios.put("healthy", new Scenario("healthy", "All systems operational",
                true, true, true, true, false, 0.0, 0));
        mockScenarios.put("unhealthy", new Scenario("unhealthy", "All systems down",
                false, false, false, false, true, 1.0, 0));

        when(scenarioService.getAllScenarios()).thenReturn(mockScenarios);

        ResponseEntity<Map<String, Object>> response = controlController.listScenarios();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().get("count"));
        assertTrue(response.getBody().containsKey("scenarios"));
    }

    @Test
    void testApplyScenarioSuccess() {
        Scenario healthyScenario = new Scenario("healthy", "All systems operational",
                true, true, true, true, false, 0.0, 0);

        when(scenarioService.getScenario("healthy")).thenReturn(healthyScenario);
        doNothing().when(scenarioService).applyScenario("healthy");

        ResponseEntity<Map<String, Object>> response = controlController.applyScenario("healthy");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("success", response.getBody().get("status"));
        assertEquals("Applied scenario: healthy", response.getBody().get("message"));
        assertEquals(healthyScenario, response.getBody().get("scenario"));
        assertEquals("us-east-1a", response.getBody().get("availabilityZone"));

        verify(scenarioService, times(1)).applyScenario("healthy");
    }

    @Test
    void testApplyScenarioNotFound() {
        when(scenarioService.getScenario("unknown")).thenReturn(null);

        ResponseEntity<Map<String, Object>> response = controlController.applyScenario("unknown");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("error"));
        assertTrue(response.getBody().get("error").toString().contains("Unknown scenario"));

        verify(scenarioService, never()).applyScenario(anyString());
    }

    @Test
    void testApplyScenarioException() {
        Scenario scenario = new Scenario("healthy", "All systems operational",
                true, true, true, true, false, 0.0, 0);

        when(scenarioService.getScenario("healthy")).thenReturn(scenario);
        doThrow(new RuntimeException("Test exception")).when(scenarioService).applyScenario("healthy");

        ResponseEntity<Map<String, Object>> response = controlController.applyScenario("healthy");

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("error"));
    }

    @Test
    void testReset() {
        Scenario healthyScenario = new Scenario("healthy", "All systems operational",
                true, true, true, true, false, 0.0, 0);

        when(scenarioService.getScenario("healthy")).thenReturn(healthyScenario);
        doNothing().when(scenarioService).reset();

        ResponseEntity<Map<String, Object>> response = controlController.reset();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("success", response.getBody().get("status"));
        assertEquals("Reset to healthy scenario", response.getBody().get("message"));
        assertEquals(healthyScenario, response.getBody().get("scenario"));
        assertEquals("us-east-1a", response.getBody().get("availabilityZone"));

        verify(scenarioService, times(1)).reset();
    }

    @Test
    void testResetException() {
        doThrow(new RuntimeException("Test exception")).when(scenarioService).reset();

        ResponseEntity<Map<String, Object>> response = controlController.reset();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("error"));
    }

    @Test
    void testApplyCustomConfig() {
        Scenario customScenario = new Scenario("custom", "Custom config",
                true, false, true, false, true, 0.3, 1000);

        doNothing().when(scenarioService).applyConfiguration(customScenario);

        ResponseEntity<Map<String, Object>> response = controlController.applyCustomConfig(customScenario);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("success", response.getBody().get("status"));
        assertEquals("Applied custom configuration", response.getBody().get("message"));
        assertEquals(customScenario, response.getBody().get("configuration"));
        assertEquals("us-east-1a", response.getBody().get("availabilityZone"));

        verify(scenarioService, times(1)).applyConfiguration(customScenario);
    }

    @Test
    void testApplyCustomConfigNull() {
        ResponseEntity<Map<String, Object>> response = controlController.applyCustomConfig(null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("error"));
        assertTrue(response.getBody().get("error").toString().contains("required"));

        verify(scenarioService, never()).applyConfiguration(any());
    }

    @Test
    void testApplyCustomConfigException() {
        Scenario customScenario = new Scenario("custom", "Custom config",
                true, false, true, false, true, 0.3, 1000);

        doThrow(new RuntimeException("Test exception")).when(scenarioService).applyConfiguration(customScenario);

        ResponseEntity<Map<String, Object>> response = controlController.applyCustomConfig(customScenario);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("error"));
    }

    @Test
    void testGetStatus() {
        when(appConfigProperties.isKeepaliveEnabled()).thenReturn(true);
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);
        when(appConfigProperties.isDatabaseHealthEnabled()).thenReturn(true);
        when(appConfigProperties.isExternalServiceHealthEnabled()).thenReturn(true);
        when(appConfigProperties.isSimulateFailure()).thenReturn(false);
        when(appConfigProperties.getFailureRate()).thenReturn(0.0);
        when(appConfigProperties.getResponseDelay()).thenReturn(0);
        when(appConfigProperties.getConfigurationSource()).thenReturn("default");
        when(appConfigProperties.getLastUpdated()).thenReturn("2024-01-01T00:00:00Z");

        ResponseEntity<Map<String, Object>> response = controlController.getStatus();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().containsKey("configuration"));
        assertTrue(response.getBody().containsKey("environment"));
        assertTrue(response.getBody().containsKey("timestamp"));

        @SuppressWarnings("unchecked")
        Map<String, Object> config = (Map<String, Object>) response.getBody().get("configuration");
        assertEquals(true, config.get("keepaliveEnabled"));
        assertEquals(true, config.get("readinessEnabled"));
        assertEquals(false, config.get("simulateFailure"));

        @SuppressWarnings("unchecked")
        Map<String, Object> environment = (Map<String, Object>) response.getBody().get("environment");
        assertEquals("us-east-1a", environment.get("availabilityZone"));
        assertEquals("test-cluster", environment.get("cluster"));
        assertEquals("test-task-123", environment.get("taskId"));
    }

    @Test
    void testGetStatusWithNullMetadata() {
        when(ecsMetadataService.getCluster()).thenReturn(null);
        when(ecsMetadataService.getTaskId()).thenReturn(null);
        when(appConfigProperties.isKeepaliveEnabled()).thenReturn(true);
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);
        when(appConfigProperties.isDatabaseHealthEnabled()).thenReturn(true);
        when(appConfigProperties.isExternalServiceHealthEnabled()).thenReturn(true);
        when(appConfigProperties.isSimulateFailure()).thenReturn(false);
        when(appConfigProperties.getFailureRate()).thenReturn(0.0);
        when(appConfigProperties.getResponseDelay()).thenReturn(0);
        when(appConfigProperties.getConfigurationSource()).thenReturn("local");

        ResponseEntity<Map<String, Object>> response = controlController.getStatus();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        @SuppressWarnings("unchecked")
        Map<String, Object> environment = (Map<String, Object>) response.getBody().get("environment");
        assertEquals("us-east-1a", environment.get("availabilityZone"));
        assertFalse(environment.containsKey("cluster"));
        assertFalse(environment.containsKey("taskId"));
    }
}
