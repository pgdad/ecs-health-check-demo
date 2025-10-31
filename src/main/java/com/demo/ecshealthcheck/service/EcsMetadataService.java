package com.demo.ecshealthcheck.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Service to retrieve ECS task metadata including Availability Zone.
 * Uses ECS_CONTAINER_METADATA_URI_V4 environment variable.
 */
@Service
public class EcsMetadataService {

    private static final Logger log = LoggerFactory.getLogger(EcsMetadataService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    private String availabilityZone;
    private String taskArn;
    private String cluster;
    private String taskId;
    private String privateIp;

    public EcsMetadataService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    /**
     * Initialize metadata on startup.
     * Fetches ECS task metadata to determine the Availability Zone.
     */
    @PostConstruct
    public void initialize() {
        fetchMetadata();
    }

    /**
     * Fetch ECS task metadata from the metadata endpoint.
     */
    private void fetchMetadata() {
        try {
            String metadataUri = System.getenv("ECS_CONTAINER_METADATA_URI_V4");

            if (metadataUri == null || metadataUri.isEmpty()) {
                log.warn("ECS_CONTAINER_METADATA_URI_V4 not found. Running outside of ECS? Using defaults.");
                this.availabilityZone = "local";
                return;
            }

            // Fetch task metadata
            String taskMetadataUrl = metadataUri + "/task";
            log.info("Fetching ECS task metadata from: {}", taskMetadataUrl);

            String response = webClient.get()
                    .uri(taskMetadataUrl)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null) {
                JsonNode root = objectMapper.readTree(response);

                // Extract availability zone
                if (root.has("AvailabilityZone")) {
                    this.availabilityZone = root.get("AvailabilityZone").asText();
                    log.info("Detected Availability Zone: {}", this.availabilityZone);
                }

                // Extract task ARN
                if (root.has("TaskARN")) {
                    this.taskArn = root.get("TaskARN").asText();
                    // Extract task ID from ARN
                    if (this.taskArn != null && this.taskArn.contains("/")) {
                        this.taskId = this.taskArn.substring(this.taskArn.lastIndexOf("/") + 1);
                    }
                }

                // Extract cluster
                if (root.has("Cluster")) {
                    this.cluster = root.get("Cluster").asText();
                    if (this.cluster != null && this.cluster.contains("/")) {
                        this.cluster = this.cluster.substring(this.cluster.lastIndexOf("/") + 1);
                    }
                }

                // Extract private IP from containers
                if (root.has("Containers") && root.get("Containers").isArray()) {
                    JsonNode containers = root.get("Containers");
                    if (containers.size() > 0) {
                        JsonNode firstContainer = containers.get(0);
                        if (firstContainer.has("Networks") && firstContainer.get("Networks").isArray()) {
                            JsonNode networks = firstContainer.get("Networks");
                            if (networks.size() > 0) {
                                JsonNode network = networks.get(0);
                                if (network.has("IPv4Addresses") && network.get("IPv4Addresses").isArray()) {
                                    JsonNode ips = network.get("IPv4Addresses");
                                    if (ips.size() > 0) {
                                        this.privateIp = ips.get(0).asText();
                                    }
                                }
                            }
                        }
                    }
                }

                log.info("ECS Metadata loaded - AZ: {}, Cluster: {}, Task ID: {}",
                        availabilityZone, cluster, taskId);
            }

        } catch (Exception e) {
            log.error("Failed to fetch ECS metadata: {}", e.getMessage());
            this.availabilityZone = "unknown";
        }
    }

    /**
     * Get the current Availability Zone where this task is running.
     * This is the key method used for AZ-specific configuration.
     */
    public String getAvailabilityZone() {
        return availabilityZone != null ? availabilityZone : "unknown";
    }

    public String getTaskArn() {
        return taskArn;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getCluster() {
        return cluster;
    }

    public String getPrivateIp() {
        return privateIp;
    }
}
