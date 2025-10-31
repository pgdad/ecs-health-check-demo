package com.demo.ecshealthcheck.health;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Custom Readiness Health Indicator Tests")
class CustomReadinessHealthIndicatorTest {

    private CustomReadinessHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        healthIndicator = new CustomReadinessHealthIndicator();
    }

    @Test
    @DisplayName("Should return UP status when ready")
    void shouldReturnUpWhenReady() {
        // Arrange
        healthIndicator.setReady(true);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.UP, health.getStatus());
        assertTrue((Boolean) health.getDetails().get("ready"));
    }

    @Test
    @DisplayName("Should return DOWN status when not ready")
    void shouldReturnDownWhenNotReady() {
        // Arrange
        healthIndicator.setReady(false);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.DOWN, health.getStatus());
        assertFalse((Boolean) health.getDetails().get("ready"));
        assertTrue(health.getDetails().containsKey("reason"));
    }

    @Test
    @DisplayName("Should toggle readiness state correctly")
    void shouldToggleReadinessState() {
        // Start as ready
        healthIndicator.setReady(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());

        // Toggle to not ready
        healthIndicator.setReady(false);
        assertEquals(Status.DOWN, healthIndicator.health().getStatus());

        // Toggle back to ready
        healthIndicator.setReady(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());
    }
}
