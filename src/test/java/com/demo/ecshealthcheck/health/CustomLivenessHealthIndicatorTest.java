package com.demo.ecshealthcheck.health;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Custom Liveness Health Indicator Tests")
class CustomLivenessHealthIndicatorTest {

    private CustomLivenessHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        healthIndicator = new CustomLivenessHealthIndicator();
    }

    @Test
    @DisplayName("Should return UP status when alive")
    void shouldReturnUpWhenAlive() {
        // Arrange
        healthIndicator.setAlive(true);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.UP, health.getStatus());
        assertTrue((Boolean) health.getDetails().get("alive"));
    }

    @Test
    @DisplayName("Should return DOWN status when not alive")
    void shouldReturnDownWhenNotAlive() {
        // Arrange
        healthIndicator.setAlive(false);

        // Act
        Health health = healthIndicator.health();

        // Assert
        assertEquals(Status.DOWN, health.getStatus());
        assertFalse((Boolean) health.getDetails().get("alive"));
        assertTrue(health.getDetails().containsKey("reason"));
    }

    @Test
    @DisplayName("Should toggle liveness state correctly")
    void shouldToggleLivenessState() {
        // Start as alive
        healthIndicator.setAlive(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());

        // Toggle to not alive
        healthIndicator.setAlive(false);
        assertEquals(Status.DOWN, healthIndicator.health().getStatus());

        // Toggle back to alive
        healthIndicator.setAlive(true);
        assertEquals(Status.UP, healthIndicator.health().getStatus());
    }
}
