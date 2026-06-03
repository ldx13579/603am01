package com.campus.ticket.service;

import com.campus.ticket.dto.OrderCacheDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class CheckinCacheService {
    private static final Logger log = LoggerFactory.getLogger(CheckinCacheService.class);
    private static final String ORDER_KEY_PREFIX = "checkin:order:";
    private static final String LOCK_KEY_PREFIX = "checkin:lock:";
    private static final String DONE_KEY_PREFIX = "checkin:done:";
    private static final long ORDER_CACHE_TTL_HOURS = 24;
    private static final long LOCK_TTL_SECONDS = 10;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public CheckinCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public void cacheOrderInfo(String orderNo, OrderCacheDTO dto) {
        try {
            String json = objectMapper.writeValueAsString(dto);
            redisTemplate.opsForValue().set(ORDER_KEY_PREFIX + orderNo, json, ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Redis cacheOrderInfo failed for {}: {}", orderNo, e.getMessage());
        }
    }

    public OrderCacheDTO getOrderCache(String orderNo) {
        try {
            String json = redisTemplate.opsForValue().get(ORDER_KEY_PREFIX + orderNo);
            if (json != null) {
                return objectMapper.readValue(json, OrderCacheDTO.class);
            }
        } catch (Exception e) {
            log.warn("Redis getOrderCache failed for {}: {}", orderNo, e.getMessage());
        }
        return null;
    }

    public boolean tryAcquireLock(String orderNo) {
        try {
            Boolean result = redisTemplate.opsForValue()
                    .setIfAbsent(LOCK_KEY_PREFIX + orderNo, "1", LOCK_TTL_SECONDS, TimeUnit.SECONDS);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            log.warn("Redis tryAcquireLock failed for {}: {}", orderNo, e.getMessage());
            return true;
        }
    }

    public void releaseLock(String orderNo) {
        try {
            redisTemplate.delete(LOCK_KEY_PREFIX + orderNo);
        } catch (Exception e) {
            log.warn("Redis releaseLock failed for {}: {}", orderNo, e.getMessage());
        }
    }

    public boolean isAlreadyCheckedIn(String orderNo) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(DONE_KEY_PREFIX + orderNo));
        } catch (Exception e) {
            log.warn("Redis isAlreadyCheckedIn failed for {}: {}", orderNo, e.getMessage());
            return false;
        }
    }

    public void markCheckedIn(String orderNo) {
        try {
            redisTemplate.opsForValue().set(DONE_KEY_PREFIX + orderNo, "1", ORDER_CACHE_TTL_HOURS, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Redis markCheckedIn failed for {}: {}", orderNo, e.getMessage());
        }
    }
}
