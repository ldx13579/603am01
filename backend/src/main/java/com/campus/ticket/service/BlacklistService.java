package com.campus.ticket.service;

import com.campus.ticket.entity.BlacklistRecord;
import com.campus.ticket.entity.CancelRecord;
import com.campus.ticket.repository.BlacklistRecordRepository;
import com.campus.ticket.repository.CancelRecordRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class BlacklistService {
    private static final int MAX_CANCELS = 3;
    private static final int WINDOW_DAYS = 7;
    private static final String CAPTCHA_KEY_PREFIX = "captcha:";
    private static final long CAPTCHA_TTL_LOW_RISK = 5;
    private static final long CAPTCHA_TTL_MEDIUM_RISK = 3;
    private static final long CAPTCHA_TTL_HIGH_RISK = 2;

    private final BlacklistRecordRepository blacklistRecordRepository;
    private final CancelRecordRepository cancelRecordRepository;
    private final StringRedisTemplate redisTemplate;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Random random = new Random();

    public BlacklistService(BlacklistRecordRepository blacklistRecordRepository,
                            CancelRecordRepository cancelRecordRepository,
                            StringRedisTemplate redisTemplate,
                            NotificationService notificationService,
                            AuditService auditService) {
        this.blacklistRecordRepository = blacklistRecordRepository;
        this.cancelRecordRepository = cancelRecordRepository;
        this.redisTemplate = redisTemplate;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public void recordCancellation(Long userId) {
        CancelRecord cr = new CancelRecord(userId, LocalDateTime.now());
        cancelRecordRepository.save(cr);

        LocalDateTime windowStart = LocalDateTime.now().minusDays(WINDOW_DAYS);
        long count = cancelRecordRepository.countByUserIdAndCancelledAtAfter(userId, windowStart);
        if (count >= MAX_CANCELS) {
            BlacklistRecord br = blacklistRecordRepository.findByUserId(userId)
                    .orElse(new BlacklistRecord());
            br.setUserId(userId);
            br.setBlacklisted(true);
            br.setBlacklistedAt(LocalDateTime.now());
            blacklistRecordRepository.save(br);
            notificationService.notifyBlacklistApplied(userId, count);
            auditService.logBlacklistApplied(userId, count);
        }
    }

    public boolean isBlacklisted(Long userId) {
        Optional<BlacklistRecord> opt = blacklistRecordRepository.findByUserId(userId);
        return opt.isPresent() && Boolean.TRUE.equals(opt.get().getBlacklisted());
    }

    public Map<String, Object> generateCaptcha(Long userId) {
        int a = random.nextInt(90) + 10;
        int b = random.nextInt(90) + 10;
        String[] ops = {"+", "-", "*"};
        String op = ops[random.nextInt(ops.length)];

        int answer;
        switch (op) {
            case "+": answer = a + b; break;
            case "-": answer = a - b; break;
            default: answer = a * b; break;
        }

        String captchaId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String question = a + " " + op + " " + b + " = ?";

        long ttl = getCaptchaTtlMinutes(userId);

        try {
            redisTemplate.opsForValue().set(
                    CAPTCHA_KEY_PREFIX + captchaId,
                    String.valueOf(answer),
                    ttl, TimeUnit.MINUTES);
        } catch (Exception e) {
            throw new RuntimeException("验证码生成失败，请稍后重试");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("captchaId", captchaId);
        result.put("question", question);
        result.put("expiresInMinutes", ttl);
        return result;
    }

    private long getCaptchaTtlMinutes(Long userId) {
        LocalDateTime windowStart = LocalDateTime.now().minusDays(WINDOW_DAYS);
        long cancelCount = cancelRecordRepository.countByUserIdAndCancelledAtAfter(userId, windowStart);
        if (cancelCount >= 6) {
            return CAPTCHA_TTL_HIGH_RISK;
        } else if (cancelCount >= 4) {
            return CAPTCHA_TTL_MEDIUM_RISK;
        }
        return CAPTCHA_TTL_LOW_RISK;
    }

    @Transactional
    public boolean verifyCaptcha(Long userId, String captchaId, String answer) {
        String key = CAPTCHA_KEY_PREFIX + captchaId;
        String expected;
        try {
            expected = redisTemplate.opsForValue().get(key);
            redisTemplate.delete(key);
        } catch (Exception e) {
            return false;
        }

        if (expected == null || !expected.equals(answer)) {
            return false;
        }

        BlacklistRecord br = blacklistRecordRepository.findByUserId(userId).orElse(null);
        if (br != null) {
            br.setBlacklisted(false);
            br.setVerifiedAt(LocalDateTime.now());
            blacklistRecordRepository.save(br);
            notificationService.notifyBlacklistLifted(userId);
            auditService.logBlacklistLifted(userId);
        }
        return true;
    }

    public Map<String, Object> getStatus(Long userId) {
        LocalDateTime windowStart = LocalDateTime.now().minusDays(WINDOW_DAYS);
        long cancelCount = cancelRecordRepository.countByUserIdAndCancelledAtAfter(userId, windowStart);
        boolean blacklisted = isBlacklisted(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("blacklisted", blacklisted);
        result.put("cancelCount", cancelCount);
        result.put("maxCancels", MAX_CANCELS);
        result.put("windowDays", WINDOW_DAYS);
        return result;
    }
}
