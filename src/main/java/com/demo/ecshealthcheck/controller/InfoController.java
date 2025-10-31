package com.demo.ecshealthcheck.controller;

import com.demo.ecshealthcheck.model.ApplicationInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootVersion;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for application information.
 */
@RestController
@RequestMapping("/api/info")
public class InfoController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${app.version}")
    private String appVersion;

    @Value("${app.build-timestamp}")
    private String buildTimestamp;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getInfo() {
        Map<String, Object> response = new HashMap<>();

        // Application info
        ApplicationInfo appInfo = new ApplicationInfo(
                applicationName,
                appVersion,
                SpringBootVersion.getVersion(),
                System.getProperty("java.version"),
                buildTimestamp
        );

        response.put("application", Map.of(
                "name", appInfo.getName(),
                "version", appInfo.getVersion(),
                "springBootVersion", appInfo.getSpringBootVersion(),
                "javaVersion", appInfo.getJavaVersion(),
                "buildTimestamp", appInfo.getBuildTimestamp()
        ));

        return ResponseEntity.ok(response);
    }
}
