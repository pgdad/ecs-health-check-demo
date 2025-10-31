package com.demo.ecshealthcheck.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * Configuration properties loaded from AWS AppConfig.
 * Uses @RefreshScope to allow runtime updates without restart.
 * Configuration is AZ-specific based on where the container is running.
 */
@Component
@RefreshScope
@ConfigurationProperties(prefix = "health")
public class AppConfigProperties {

    private boolean keepaliveEnabled = true;
    private boolean readinessEnabled = true;
    private boolean databaseHealthEnabled = true;
    private boolean externalServiceHealthEnabled = true;
    private boolean simulateFailure = false;
    private double failureRate = 0.0;
    private int responseDelay = 0;
    private String lastUpdated;

    // Track which configuration source is being used
    private String configurationSource = "default";  // "default", "us-east-1a", etc.
    private String availabilityZone;

    // Getters and Setters

    public boolean isKeepaliveEnabled() {
        return keepaliveEnabled;
    }

    public void setKeepaliveEnabled(boolean keepaliveEnabled) {
        this.keepaliveEnabled = keepaliveEnabled;
    }

    public boolean isReadinessEnabled() {
        return readinessEnabled;
    }

    public void setReadinessEnabled(boolean readinessEnabled) {
        this.readinessEnabled = readinessEnabled;
    }

    public boolean isDatabaseHealthEnabled() {
        return databaseHealthEnabled;
    }

    public void setDatabaseHealthEnabled(boolean databaseHealthEnabled) {
        this.databaseHealthEnabled = databaseHealthEnabled;
    }

    public boolean isExternalServiceHealthEnabled() {
        return externalServiceHealthEnabled;
    }

    public void setExternalServiceHealthEnabled(boolean externalServiceHealthEnabled) {
        this.externalServiceHealthEnabled = externalServiceHealthEnabled;
    }

    public boolean isSimulateFailure() {
        return simulateFailure;
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    public double getFailureRate() {
        return failureRate;
    }

    public void setFailureRate(double failureRate) {
        this.failureRate = failureRate;
    }

    public int getResponseDelay() {
        return responseDelay;
    }

    public void setResponseDelay(int responseDelay) {
        this.responseDelay = responseDelay;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getConfigurationSource() {
        return configurationSource;
    }

    public void setConfigurationSource(String configurationSource) {
        this.configurationSource = configurationSource;
    }

    public String getAvailabilityZone() {
        return availabilityZone;
    }

    public void setAvailabilityZone(String availabilityZone) {
        this.availabilityZone = availabilityZone;
    }

    @Override
    public String toString() {
        return "AppConfigProperties{" +
                "keepaliveEnabled=" + keepaliveEnabled +
                ", readinessEnabled=" + readinessEnabled +
                ", databaseHealthEnabled=" + databaseHealthEnabled +
                ", externalServiceHealthEnabled=" + externalServiceHealthEnabled +
                ", simulateFailure=" + simulateFailure +
                ", failureRate=" + failureRate +
                ", responseDelay=" + responseDelay +
                ", configurationSource='" + configurationSource + '\'' +
                ", availabilityZone='" + availabilityZone + '\'' +
                ", lastUpdated='" + lastUpdated + '\'' +
                '}';
    }
}
