package com.finpath.core.controller;

import com.finpath.core.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.info.BuildProperties;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Health check endpoints for monitoring and load balancers.
 */
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Health", description = "Health check endpoints")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Optional<BuildProperties> buildProperties;

    /**
     * Simple liveness check.
     */
    @GetMapping("/live")
    @Operation(summary = "Liveness check", description = "Returns 200 if the application is running")
    public ResponseEntity<ApiResponse<Map<String, String>>> liveness() {
        return ResponseEntity.ok(ApiResponse.success(Map.of(
            "status", "UP",
            "timestamp", Instant.now().toString()
        )));
    }

    /**
     * Readiness check including dependencies.
     */
    @GetMapping("/ready")
    @Operation(summary = "Readiness check", description = "Returns 200 if all dependencies are healthy")
    public ResponseEntity<ApiResponse<Map<String, Object>>> readiness() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", Instant.now().toString());
        
        // Check database
        try {
            long start = System.currentTimeMillis();
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            long duration = System.currentTimeMillis() - start;
            health.put("database", Map.of("status", "UP", "responseTimeMs", duration));
        } catch (Exception e) {
            log.error("Database health check failed", e);
            health.put("database", Map.of("status", "DOWN", "error", e.getMessage()));
            health.put("status", "DOWN");
        }

        // Check Redis
        try {
            long start = System.currentTimeMillis();
            redisTemplate.opsForValue().get("health-check");
            long duration = System.currentTimeMillis() - start;
            health.put("redis", Map.of("status", "UP", "responseTimeMs", duration));
        } catch (Exception e) {
            log.error("Redis health check failed", e);
            health.put("redis", Map.of("status", "DOWN", "error", e.getMessage()));
            // Redis being down is not critical
        }

        // Check Kafka
        try {
            Map<String, Object> metrics = kafkaTemplate.metrics();
            health.put("kafka", Map.of("status", "UP", "connected", !metrics.isEmpty()));
        } catch (Exception e) {
            log.error("Kafka health check failed", e);
            health.put("kafka", Map.of("status", "DOWN", "error", e.getMessage()));
            // Kafka being down is not critical for readiness
        }

        if ("DOWN".equals(health.get("status"))) {
            return ResponseEntity.status(503).body(ApiResponse.success(health));
        }
        
        return ResponseEntity.ok(ApiResponse.success(health));
    }

    /**
     * Detailed health information.
     */
    @GetMapping
    @Operation(summary = "Detailed health information")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> health = new HashMap<>();
        
        // Basic info
        health.put("status", "UP");
        health.put("timestamp", Instant.now().toString());
        
        // Version info
        buildProperties.ifPresent(props -> {
            health.put("version", props.getVersion());
            health.put("name", props.getName());
            health.put("buildTime", props.getTime());
        });
        
        // Runtime info
        Runtime runtime = Runtime.getRuntime();
        health.put("runtime", Map.of(
            "availableProcessors", runtime.availableProcessors(),
            "freeMemoryMb", runtime.freeMemory() / (1024 * 1024),
            "totalMemoryMb", runtime.totalMemory() / (1024 * 1024),
            "maxMemoryMb", runtime.maxMemory() / (1024 * 1024)
        ));

        return ResponseEntity.ok(ApiResponse.success(health));
    }
}
