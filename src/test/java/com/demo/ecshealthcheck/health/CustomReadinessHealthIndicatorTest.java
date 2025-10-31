package com.demo.ecshealthcheck.health;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Custom Readiness Health Indicator Tests")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomReadinessHealthIndicatorTest {

    private CustomReadinessHealthIndicator healthIndicator;

    @Mock
    private AppConfigProperties appConfigProperties;

    @Mock
    private EcsMetadataService ecsMetadataService;

    @BeforeEach
    void setUp() {
        // Setup default mock behavior
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);
        when(appConfigProperties.isSimulateFailure()).thenReturn(false);
        when(appConfigProperties.getResponseDelay()).thenReturn(0);
        when(appConfigProperties.getConfigurationSource()).thenReturn("test");
        when(ecsMetadataService.getAvailabilityZone()).thenReturn("us-east-1a");
        when(ecsMetadataService.getCluster()).thenReturn("test-cluster");
        when(ecsMetadataService.getTaskId()).thenReturn("task-123");

        healthIndicator = new CustomReadinessHealthIndicator(appConfigProperties, ecsMetadataService);
    }

    @Test
    @DisplayName("Should return UP status when ready")
    void shouldReturnUpWhenReady() {
        // Arrange - already configured in setUp()
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.UP, health.getStatus());
        assertTrue((Boolean) health.getDetails().get("ready"));
        assertEquals("us-east-1a", health.getDetails().get("availabilityZone"));
        assertEquals("test", health.getDetails().get("configurationSource"));
    }

    @Test
    @DisplayName("Should return DOWN status when not ready")
    void shouldReturnDownWhenNotReady() {
        // Arrange
        when(appConfigProperties.isReadinessEnabled()).thenReturn(false);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.DOWN, health.getStatus());
        assertFalse((Boolean) health.getDetails().get("ready"));
        assertTrue(health.getDetails().containsKey("reason"));
        assertEquals("Readiness check disabled via AppConfig", health.getDetails().get("reason"));
    }

    @Test
    @DisplayName("Should toggle readiness state correctly")
    void shouldToggleReadinessState() {
        // Start as ready
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());

        // Toggle to not ready
        when(appConfigProperties.isReadinessEnabled()).thenReturn(false);
        assertEquals(Status.DOWN, healthIndicator.health().getStatus());

        // Toggle back to ready
        when(appConfigProperties.isReadinessEnabled()).thenReturn(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());
    }

    @Test
    @DisplayName("Should simulate failures when configured")
    void shouldSimulateFailures() {
        // Arrange
        when(appConfigProperties.isSimulateFailure()).thenReturn(true);
        when(appConfigProperties.getFailureRate()).thenReturn(1.0); // 100% failure rate

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.DOWN, health.getStatus());
        assertFalse((Boolean) health.getDetails().get("ready"));
        assertEquals("Simulated failure", health.getDetails().get("reason"));
        assertEquals(1.0, health.getDetails().get("failureRate"));
    }
}
