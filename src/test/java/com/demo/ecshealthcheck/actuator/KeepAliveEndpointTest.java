package com.demo.ecshealthcheck.actuator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("KeepAlive Endpoint Tests")
class KeepAliveEndpointTest {

    private KeepAliveEndpoint keepAliveEndpoint;

    @BeforeEach
    void setUp() {
        keepAliveEndpoint = new KeepAliveEndpoint();
    }

    @Test
    @DisplayName("Should return UP status")
    void shouldReturnUpStatus() {
        // Act
        Map<String, Object> response = keepAliveEndpoint.keepAlive();

        // Assert
        assertEquals("UP", response.get("status"));
    }

    @Test
    @DisplayName("Should include details with uptime and timestamp")
    void shouldIncludeDetails() {
        // Act
        Map<String, Object> response = keepAliveEndpoint.keepAlive();

        // Assert
        assertTrue(response.containsKey("details"));

        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) response.get("details");

        assertTrue(details.containsKey("uptime"));
        assertTrue(details.containsKey("timestamp"));
        assertTrue(details.containsKey("enabled"));
        assertNotNull(details.get("uptime"));
        assertNotNull(details.get("timestamp"));
        assertTrue((Boolean) details.get("enabled"));
    }

    @Test
    @DisplayName("Should format uptime correctly")
    void shouldFormatUptimeCorrectly() throws InterruptedException {
        // Act - call multiple times with small delay
        Map<String, Object> response1 = keepAliveEndpoint.keepAlive();
        Thread.sleep(100);
        Map<String, Object> response2 = keepAliveEndpoint.keepAlive();

        // Assert - uptime should be present in both
        @SuppressWarnings("unchecked")
        Map<String, Object> details1 = (Map<String, Object>) response1.get("details");
        @SuppressWarnings("unchecked")
        Map<String, Object> details2 = (Map<String, Object>) response2.get("details");

        String uptime1 = (String) details1.get("uptime");
        String uptime2 = (String) details2.get("uptime");

        // Both should match pattern: "Xh Xm Xs"
        assertTrue(uptime1.matches("\\d+h \\d+m \\d+s"));
        assertTrue(uptime2.matches("\\d+h \\d+m \\d+s"));
    }
}
