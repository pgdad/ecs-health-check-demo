package com.demo.ecshealthcheck.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator for liveness probe.
 * Indicates if the application process is alive.
 */
@Component("livenessProbe")
public class CustomLivenessHealthIndicator implements HealthIndicator {

    private boolean alive = true;

    @Override
    public Health health() {
        if (alive) {
            return Health.up()
                    .withDetail("alive", true)
                    .build();
        } else {
            return Health.down()
                    .withDetail("alive", false)
                    .withDetail("reason", "Liveness check failed")
                    .build();
        }
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public boolean isAlive() {
        return alive;
    }
}
