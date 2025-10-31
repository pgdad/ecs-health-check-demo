package com.demo.ecshealthcheck.model;

/**
 * Model class for application information.
 */
public class ApplicationInfo {
    private String name;
    private String version;
    private String springBootVersion;
    private String javaVersion;
    private String buildTimestamp;

    public ApplicationInfo() {
    }

    public ApplicationInfo(String name, String version, String springBootVersion,
                          String javaVersion, String buildTimestamp) {
        this.name = name;
        this.version = version;
        this.springBootVersion = springBootVersion;
        this.javaVersion = javaVersion;
        this.buildTimestamp = buildTimestamp;
    }

    // Getters and Setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getSpringBootVersion() {
        return springBootVersion;
    }

    public void setSpringBootVersion(String springBootVersion) {
        this.springBootVersion = springBootVersion;
    }

    public String getJavaVersion() {
        return javaVersion;
    }

    public void setJavaVersion(String javaVersion) {
        this.javaVersion = javaVersion;
    }

    public String getBuildTimestamp() {
        return buildTimestamp;
    }

    public void setBuildTimestamp(String buildTimestamp) {
        this.buildTimestamp = buildTimestamp;
    }
}
