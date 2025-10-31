package com.demo.ecshealthcheck.actuator;

import com.demo.ecshealthcheck.config.AppConfigProperties;
import com.demo.ecshealthcheck.service.EcsMetadataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("KeepAlive Endpoint Tests")
@ExtendWith(MockitoExtension.class)
class KeepAliveEndpointTest {

    private KeepAliveEndpoint keepAliveEndpoint;

    @Mock
    private AppConfigProperties appConfigProperties;

    @Mock
    private EcsMetadataService ecsMetadataService;

    @BeforeEach
    void setUp() {
        // Setup default mock behavior
        when(appConfigProperties.isKeepaliveEnabled()).thenReturn(true);
        when(appConfigProperties.isSimulateFailure()).thenReturn(false);
        when(appConfigProperties.getResponseDelay()).thenReturn(0);
        when(appConfigProperties.getConfigurationSource()).thenReturn("test");
        when(ecsMetadataService.getAvailabilityZone()).thenReturn("us-east-1a");
        when(ecsMetadataService.getCluster()).thenReturn("test-cluster");
        when(ecsMetadataService.getTaskId()).thenReturn("task-123");

        keepAliveEndpoint = new KeepAliveEndpoint(appConfigProperties, ecsMetadataService);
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
        assertTrue(details.containsKey("availabilityZone"));
        assertTrue(details.containsKey("configurationSource"));
        assertNotNull(details.get("uptime"));
        assertNotNull(details.get("timestamp"));
        assertTrue((Boolean) details.get("enabled"));
        assertEquals("us-east-1a", details.get("availabilityZone"));
        assertEquals("test", details.get("configurationSource"));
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
