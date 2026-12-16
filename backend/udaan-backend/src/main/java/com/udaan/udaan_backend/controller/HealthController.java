
package com.udaan.udaan_backend.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final String storageProvider;

    public HealthController(
            JdbcTemplate jdbcTemplate,
            @Value("${udaan.storage.provider:local}") String storageProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.storageProvider = storageProvider;
    }

    @GetMapping("/api/health")
    public String health() {
        return "UDAAN Backend is running successfully!";
    }

    @GetMapping("/api/health/db")
    public Map<String, String> databaseHealth() {
        jdbcTemplate.queryForObject("SELECT 1", Integer.class);

        return Map.of("status", "Connected");
    }

    @GetMapping("/api/health/ready")
    public ResponseEntity<Map<String, String>> readiness() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of(
                    "status", "READY",
                    "database", "Connected",
                    "storageProvider", storageProvider
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "status", "NOT_READY",
                    "database", "Unavailable",
                    "storageProvider", storageProvider
            ));
        }
    }
}
