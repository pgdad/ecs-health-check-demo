package com.demo.ecshealthcheck.model;

/**
 * Represents a pre-defined test scenario for health check behavior.
 * Scenarios allow for easy testing of different failure conditions.
 */
public class Scenario {

    private String name;
    private String description;
    private boolean keepaliveEnabled;
    private boolean readinessEnabled;
    private boolean databaseHealthEnabled;
    private boolean externalServiceHealthEnabled;
    private boolean simulateFailure;
    private double failureRate;
    private int responseDelay;

    public Scenario() {
    }

    public Scenario(String name, String description,
                   boolean keepaliveEnabled, boolean readinessEnabled,
                   boolean databaseHealthEnabled, boolean externalServiceHealthEnabled,
                   boolean simulateFailure, double failureRate, int responseDelay) {
        this.name = name;
        this.description = description;
        this.keepaliveEnabled = keepaliveEnabled;
        this.readinessEnabled = readinessEnabled;
        this.databaseHealthEnabled = databaseHealthEnabled;
        this.externalServiceHealthEnabled = externalServiceHealthEnabled;
        this.simulateFailure = simulateFailure;
        this.failureRate = failureRate;
        this.responseDelay = responseDelay;
    }

    // Getters and Setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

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
}
