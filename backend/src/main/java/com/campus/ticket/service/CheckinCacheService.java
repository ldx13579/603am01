package com.campus.ticket.service;

import com.campus.ticket.dto.OrderCacheDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CheckinCacheService {
    private static final Logger log = LoggerFactory.getLogger(CheckinCacheService.class);
    private static final String ORDER_KEY_PREFIX = "checkin:order:";
    private static final String LOCK_KEY_PREFIX = "checkin:lock:";
    private static final String DONE_KEY_PREFIX = "checkin:done:";
    private static final String INVALIDATED_KEY_PREFIX = "checkin:invalidated:";
    private static final long ORDER_CACHE_TTL_HOURS = 24;
    private static final long LOCK_TTL_SECONDS = 10;
    private static final int MAX_RETRY = 3;
    private static final long RETRY_DELAY_MS = 500;

    private static final int RATE_LIMIT_PERMITS = 50;
    private static final long RATE_LIMIT_WINDOW_MS = 1000;
    private final AtomicInteger dbFallbackCounter = new AtomicInteger(0);
    private volatile long dbFallbackWindowStart = System.currentTimeMillis();

    private static final int CIRCUIT_FAILURE_THRESHOLD = 5;
    private static final long CIRCUIT_OPEN_DURATION_MS = 30000;
    private static final long HEALTH_CHECK_INTERVAL_MS = 10000;
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicLong circuitOpenedAt = new AtomicLong(0);
    private volatile boolean cacheAvailable = true;

    @Value("${checkin.cache.enabled:true}")
    private boolean cacheEnabled;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CheckinCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public boolean isCacheAvailable() {
        if (!cacheEnabled) return false;
        if (!cacheAvailable) {
            long openedAt = circuitOpenedAt.get();
            if (System.currentTimeMillis() - openedAt > CIRCUIT_OPEN_DURATION_MS) {
                return false;
            }
        }
        return cacheAvailable;
    }

    @Scheduled(fixedRate = HEALTH_CHECK_INTERVAL_MS)
    public void healthCheck() {
        try {
            redisTemplate.hasKey("health:ping");
            if (!cacheAvailable) {
                log.info("Redis health check passed, restoring cache mode");
                cacheAvailable = true;
                consecutiveFailures.set(0);
            }
        } catch (Exception e) {
            if (cacheAvailable) {
                log.warn("Redis health check failed: {}", e.getMessage());
            }
            markFailure();
        }
    }

    private void markFailure() {
        int failures = consecutiveFailures.incrementAndGet();
        if (failures >= CIRCUIT_FAILURE_THRESHOLD && cacheAvailable) {
            cacheAvailable = false;
            circuitOpenedAt.set(System.currentTimeMillis());
            log.error("Redis circuit breaker OPEN after {} consecutive failures, switching to DB mode", failures);
        }
    }

    private void markSuccess() {
        if (consecutiveFailures.get() > 0) {
            consecutiveFailures.set(0);
        }
        if (!cacheAvailable) {
            cacheAvailable = true;
            log.info("Redis circuit breaker CLOSED, cache mode restored");
        }
    }

    public void cacheOrderInfo(String orderNo, OrderCacheDTO dto) {
        if (!cacheAvailable) return;
        try {
            String json = objectMapper.writeValueAsString(dto);
            redisTemplate.opsForValue().set(ORDER_KEY_PREFIX + orderNo, json, ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
            markSuccess();
        } catch (Exception e) {
            log.warn("Redis cacheOrderInfo failed for {}, scheduling retry: {}", orderNo, e.getMessage());
            markFailure();
            retryCacheOrderInfo(orderNo, dto, 1);
        }
    }

    @Async
    public void retryCacheOrderInfo(String orderNo, OrderCacheDTO dto, int attempt) {
        if (attempt > MAX_RETRY) {
            log.error("Redis cacheOrderInfo exhausted {} retries for {}", MAX_RETRY, orderNo);
            return;
        }
        try {
            Thread.sleep(RETRY_DELAY_MS * attempt);
            String json = objectMapper.writeValueAsString(dto);
            redisTemplate.opsForValue().set(ORDER_KEY_PREFIX + orderNo, json, ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
            log.info("Redis cacheOrderInfo retry succeeded for {} on attempt {}", orderNo, attempt);
            markSuccess();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.warn("Redis cacheOrderInfo retry {} failed for {}: {}", attempt, orderNo, e.getMessage());
            markFailure();
            retryCacheOrderInfo(orderNo, dto, attempt + 1);
        }
    }

    public OrderCacheDTO getOrderCache(String orderNo) {
        if (!cacheAvailable) return null;
        try {
            String json = redisTemplate.opsForValue().get(ORDER_KEY_PREFIX + orderNo);
            if (json != null) {
                markSuccess();
                return objectMapper.readValue(json, OrderCacheDTO.class);
            }
        } catch (Exception e) {
            log.warn("Redis getOrderCache failed for {}: {}", orderNo, e.getMessage());
            markFailure();
        }
        return null;
    }

    public boolean tryAcquireLock(String orderNo) {
        if (!cacheAvailable) return true;
        try {
            Boolean result = redisTemplate.opsForValue()
                    .setIfAbsent(LOCK_KEY_PREFIX + orderNo, "1", LOCK_TTL_SECONDS, TimeUnit.SECONDS);
            markSuccess();
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.warn("Redis tryAcquireLock failed for {}: {}", orderNo, e.getMessage());
            markFailure();
            return true;
        }
    }

    public void releaseLock(String orderNo) {
        if (!cacheAvailable) return;
        try {
            redisTemplate.delete(LOCK_KEY_PREFIX + orderNo);
        } catch (Exception e) {
            log.warn("Redis releaseLock failed for {}: {}", orderNo, e.getMessage());
            markFailure();
        }
    }

    public boolean isAlreadyCheckedIn(String orderNo) {
        if (!cacheAvailable) return false;
        try {
            boolean result = Boolean.TRUE.equals(redisTemplate.hasKey(DONE_KEY_PREFIX + orderNo));
            markSuccess();
            return result;
        } catch (Exception e) {
            log.warn("Redis isAlreadyCheckedIn failed for {}: {}", orderNo, e.getMessage());
            markFailure();
            return false;
        }
    }

    public void markCheckedIn(String orderNo) {
        if (!cacheAvailable) return;
        try {
            redisTemplate.opsForValue().set(DONE_KEY_PREFIX + orderNo, "1", ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
            markSuccess();
        } catch (Exception e) {
            log.warn("Redis markCheckedIn failed for {}: {}", orderNo, e.getMessage());
            markFailure();
        }
    }

    public void markInvalidated(String orderNo) {
        if (!cacheAvailable) return;
        try {
            redisTemplate.opsForValue().set(INVALIDATED_KEY_PREFIX + orderNo, "1", ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
            redisTemplate.delete(ORDER_KEY_PREFIX + orderNo);
            markSuccess();
        } catch (Exception e) {
            log.warn("Redis markInvalidated failed for {}: {}", orderNo, e.getMessage());
            markFailure();
        }
    }

    public boolean isInvalidated(String orderNo) {
        if (!cacheAvailable) return false;
        try {
            boolean result = Boolean.TRUE.equals(redisTemplate.hasKey(INVALIDATED_KEY_PREFIX + orderNo));
            markSuccess();
            return result;
        } catch (Exception e) {
            log.warn("Redis isInvalidated failed for {}: {}", orderNo, e.getMessage());
            markFailure();
            return false;
        }
    }

    public boolean allowDbFallback() {
        long now = System.currentTimeMillis();
        if (now - dbFallbackWindowStart > RATE_LIMIT_WINDOW_MS) {
            dbFallbackWindowStart = now;
            dbFallbackCounter.set(0);
        }
        return dbFallbackCounter.incrementAndGet() <= RATE_LIMIT_PERMITS;
    }
}
