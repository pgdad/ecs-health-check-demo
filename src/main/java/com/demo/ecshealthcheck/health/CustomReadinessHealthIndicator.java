package com.demo.ecshealthcheck.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator for readiness probe.
 * Indicates if the application is ready to serve traffic.
 */
@Component("readinessProbe")
public class CustomReadinessHealthIndicator implements HealthIndicator {

    private boolean ready = true;

    @Override
    public Health health() {
        if (ready) {
            return Health.up()
                    .withDetail("ready", true)
                    .build();
        } else {
            return Health.down()
                    .withDetail("ready", false)
                    .withDetail("reason", "Readiness check failed")
                    .build();
        }
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public boolean isReady() {
        return ready;
    }
}
