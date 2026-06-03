package com.campus.ticket.controller;

import com.campus.ticket.hardware.SerialTcpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    @Value("${health.failure-threshold:3}")
    private int failureThreshold;

    @Value("${health.pause-duration-seconds:120}")
    private int pauseDurationSeconds;

    private final DataSource dataSource;
    private final StringRedisTemplate redisTemplate;
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile boolean healthCheckPaused = false;
    private volatile LocalDateTime pausedAt = null;
    private volatile String pauseReason = null;

    @Autowired(required = false)
    private SerialTcpServer serialTcpServer;

    public HealthController(DataSource dataSource, StringRedisTemplate redisTemplate) {
        this.dataSource = dataSource;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public ResponseEntity<?> health() {
        Map<String, Object> status = new HashMap<>();
        status.put("timestamp", System.currentTimeMillis());

        if (healthCheckPaused) {
            if (shouldResumePause()) {
                resumeHealthCheck();
            } else {
                status.put("status", "PAUSED");
                status.put("paused_at", pausedAt.toString());
                status.put("pause_reason", pauseReason);
                status.put("consecutive_failures", consecutiveFailures.get());
                status.put("resume_after_seconds", pauseDurationSeconds);
                return ResponseEntity.ok(status);
            }
        }

        boolean dbHealthy = checkDatabase();
        boolean redisHealthy = checkRedis();

        status.put("database", dbHealthy ? "UP" : "DOWN");
        status.put("redis", redisHealthy ? "UP" : "DOWN");
        status.put("consecutive_failures", consecutiveFailures.get());
        status.put("health_check_paused", healthCheckPaused);

        if (serialTcpServer != null) {
            status.put("scanner_sessions", serialTcpServer.getActiveSessionCount());
            Map<Integer, SerialTcpServer.PortStatus> portStatuses = serialTcpServer.getPortStatuses();
            Map<String, Object> portsInfo = new HashMap<>();
            portStatuses.forEach((port, ps) -> {
                Map<String, Object> portInfo = new HashMap<>();
                portInfo.put("paused", ps.isPaused());
                portInfo.put("failures", ps.getFailureCount());
                portInfo.put("pause_reason", ps.getPauseReason());
                portsInfo.put(String.valueOf(port), portInfo);
            });
            status.put("scanner_ports", portsInfo);
        }

        if (!dbHealthy) {
            int failures = consecutiveFailures.incrementAndGet();
            status.put("status", "DEGRADED");
            status.put("consecutive_failures", failures);

            if (failures >= failureThreshold) {
                pauseHealthCheck("数据库连续 " + failures + " 次检查失败");
                status.put("action", "health_check_paused");
                log.warn("健康检查已暂停: 连续失败 {} 次达到阈值 {}", failures, failureThreshold);
            }

            return ResponseEntity.status(503).body(status);
        }

        consecutiveFailures.set(0);
        status.put("status", "UP");
        return ResponseEntity.ok(status);
    }

    @GetMapping("/liveness")
    public ResponseEntity<?> liveness() {
        if (healthCheckPaused) {
            if (shouldResumePause()) {
                resumeHealthCheck();
            } else {
                return ResponseEntity.ok("PAUSED");
            }
        }

        boolean dbOk = checkDatabase();
        if (!dbOk) {
            int failures = consecutiveFailures.incrementAndGet();
            if (failures >= failureThreshold) {
                pauseHealthCheck("liveness连续失败 " + failures + " 次");
                log.warn("Liveness检查暂停: 避免容器频繁重启, 连续失败 {} 次", failures);
                return ResponseEntity.ok("PAUSED");
            }
            return ResponseEntity.status(503).body("UNHEALTHY");
        }
        consecutiveFailures.set(0);
        return ResponseEntity.ok("OK");
    }

    @GetMapping("/readiness")
    public ResponseEntity<?> readiness() {
        if (healthCheckPaused && !shouldResumePause()) {
            return ResponseEntity.status(503).body("Health check paused - awaiting manual intervention");
        }
        boolean dbReady = checkDatabase();
        if (!dbReady) {
            return ResponseEntity.status(503).body("Database not ready");
        }
        return ResponseEntity.ok("READY");
    }

    @PostMapping("/resume")
    public ResponseEntity<?> manualResume() {
        resumeHealthCheck();
        Map<String, Object> result = new HashMap<>();
        result.put("status", "resumed");
        result.put("message", "健康检查已恢复, 失败计数已重置");
        return ResponseEntity.ok(result);
    }

    @PostMapping("/scanner/resume/{port}")
    public ResponseEntity<?> resumeScannerPort(@PathVariable int port) {
        if (serialTcpServer == null) {
            return ResponseEntity.badRequest().body("扫码服务未启用");
        }
        serialTcpServer.resumePort(port);
        Map<String, Object> result = new HashMap<>();
        result.put("port", port);
        result.put("status", "resumed");
        result.put("message", "端口 " + port + " 监听已恢复");
        return ResponseEntity.ok(result);
    }

    private void pauseHealthCheck(String reason) {
        this.healthCheckPaused = true;
        this.pausedAt = LocalDateTime.now();
        this.pauseReason = reason;
        log.error("[HEALTH-PAUSE] {} - 暂停 {}s 避免服务频繁启停", reason, pauseDurationSeconds);
    }

    private void resumeHealthCheck() {
        this.healthCheckPaused = false;
        this.pausedAt = null;
        this.pauseReason = null;
        this.consecutiveFailures.set(0);
        log.info("[HEALTH-RESUME] 健康检查已恢复");
    }

    private boolean shouldResumePause() {
        if (pausedAt == null) return true;
        return LocalDateTime.now().isAfter(pausedAt.plusSeconds(pauseDurationSeconds));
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
