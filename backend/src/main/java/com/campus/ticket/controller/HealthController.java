package com.campus.ticket.controller;

import com.campus.ticket.hardware.SerialTcpServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;

    @Autowired(required = false)
    private SerialTcpServer serialTcpServer;

    public HealthController(DataSource dataSource, StringRedisTemplate redisTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public ResponseEntity<?> health() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "UP");
        status.put("timestamp", System.currentTimeMillis());

        boolean dbHealthy = checkDatabase();
        boolean redisHealthy = checkRedis();

        status.put("database", dbHealthy ? "UP" : "DOWN");
        status.put("redis", redisHealthy ? "UP" : "DOWN");

        if (serialTcpServer != null) {
            status.put("scanner_sessions", serialTcpServer.getActiveSessionCount());
            status.put("scanner_ports", serialTcpServer.getActiveSessionIds());
        }

        if (!dbHealthy) {
            status.put("status", "DEGRADED");
            return ResponseEntity.status(503).body(status);
        }

        return ResponseEntity.ok(status);
    }

    @GetMapping("/liveness")
    public ResponseEntity<String> liveness() {
        return ResponseEntity.ok("OK");
    }

    @GetMapping("/readiness")
    public ResponseEntity<?> readiness() {
        boolean dbReady = checkDatabase();
        if (!dbReady) {
            return ResponseEntity.status(503).body("Database not ready");
        }
        return ResponseEntity.ok("READY");
    }

    private boolean checkDatabase() {
        try (Connection conn = dataSource.getConnection()) {
            return conn.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean checkRedis() {
        try {
            redisTemplate.hasKey("health:ping");
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
