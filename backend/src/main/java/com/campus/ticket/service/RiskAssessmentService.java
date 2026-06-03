package com.campus.ticket.service;

import com.campus.ticket.repository.CancelRecordRepository;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TransactionLogRepository;
import com.campus.ticket.repository.TransferListingRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class RiskAssessmentService {

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    private static final int CANCEL_WEIGHT = 30;
    private static final int TRANSFER_SELL_WEIGHT = 10;
    private static final int HIGH_FREQUENCY_WEIGHT = 20;
    private static final int BLACKLIST_HISTORY_WEIGHT = 25;

    private final CancelRecordRepository cancelRecordRepository;
    private final TransactionLogRepository transactionLogRepository;
    private final OrderRepository orderRepository;

    public RiskAssessmentService(CancelRecordRepository cancelRecordRepository,
                                 TransactionLogRepository transactionLogRepository,
                                 OrderRepository orderRepository) {
        this.cancelRecordRepository = cancelRecordRepository;
        this.transactionLogRepository = transactionLogRepository;
        this.orderRepository = orderRepository;
    }

    public Map<String, Object> assessRisk(Long userId) {
        int score = 0;
        Map<String, Object> factors = new HashMap<>();

        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        long recentCancels = cancelRecordRepository.countByUserIdAndCancelledAtAfter(userId, sevenDaysAgo);
        factors.put("recentCancels7d", recentCancels);
        if (recentCancels >= 5) {
            score += CANCEL_WEIGHT;
        } else if (recentCancels >= 3) {
            score += CANCEL_WEIGHT * 2 / 3;
        } else if (recentCancels >= 1) {
            score += CANCEL_WEIGHT / 3;
        }

        long transferSells = transactionLogRepository.countByUserIdAndActionAndCreatedAtAfter(
                userId, "TRANSFER_SOLD", thirtyDaysAgo);
        factors.put("transferSells30d", transferSells);
        if (transferSells >= 10) {
            score += TRANSFER_SELL_WEIGHT;
        } else if (transferSells >= 5) {
            score += TRANSFER_SELL_WEIGHT / 2;
        }

        long recentOrders = transactionLogRepository.countByUserIdAndActionAndCreatedAtAfter(
                userId, "ORDER_CREATE", sevenDaysAgo);
        factors.put("ordersCreated7d", recentOrders);
        if (recentOrders >= 20) {
            score += HIGH_FREQUENCY_WEIGHT;
        } else if (recentOrders >= 10) {
            score += HIGH_FREQUENCY_WEIGHT / 2;
        }

        long blacklistCount = transactionLogRepository.countByUserIdAndAction(userId, "BLACKLIST_APPLIED");
        factors.put("blacklistHistory", blacklistCount);
        if (blacklistCount >= 3) {
            score += BLACKLIST_HISTORY_WEIGHT;
        } else if (blacklistCount >= 2) {
            score += BLACKLIST_HISTORY_WEIGHT * 2 / 3;
        } else if (blacklistCount >= 1) {
            score += BLACKLIST_HISTORY_WEIGHT / 3;
        }

        double cancelRatio = 0;
        if (recentOrders > 0) {
            cancelRatio = (double) recentCancels / recentOrders;
            factors.put("cancelRatio7d", Math.round(cancelRatio * 100) + "%");
            if (cancelRatio > 0.5) {
                score += 15;
            } else if (cancelRatio > 0.3) {
                score += 8;
            }
        }

        RiskLevel level;
        if (score >= 70) {
            level = RiskLevel.CRITICAL;
        } else if (score >= 50) {
            level = RiskLevel.HIGH;
        } else if (score >= 30) {
            level = RiskLevel.MEDIUM;
        } else {
            level = RiskLevel.LOW;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("riskLevel", level.name());
        result.put("riskScore", score);
        result.put("factors", factors);
        result.put("restrictions", getRestrictions(level));
        result.put("assessedAt", LocalDateTime.now().toString());
        return result;
    }

    public RiskLevel getRiskLevel(Long userId) {
        Map<String, Object> assessment = assessRisk(userId);
        return RiskLevel.valueOf((String) assessment.get("riskLevel"));
    }

    private Map<String, Object> getRestrictions(RiskLevel level) {
        Map<String, Object> restrictions = new HashMap<>();
        switch (level) {
            case CRITICAL:
                restrictions.put("requireCaptcha", true);
                restrictions.put("captchaDifficulty", "HIGH");
                restrictions.put("purchaseCooldownSeconds", 300);
                restrictions.put("maxQuantityPerOrder", 1);
                restrictions.put("description", "极高风险: 需要高难度验证，购买间隔5分钟，单次限购1张");
                break;
            case HIGH:
                restrictions.put("requireCaptcha", true);
                restrictions.put("captchaDifficulty", "MEDIUM");
                restrictions.put("purchaseCooldownSeconds", 60);
                restrictions.put("maxQuantityPerOrder", 2);
                restrictions.put("description", "高风险: 需要验证，购买间隔1分钟，单次限购2张");
                break;
            case MEDIUM:
                restrictions.put("requireCaptcha", false);
                restrictions.put("captchaDifficulty", "LOW");
                restrictions.put("purchaseCooldownSeconds", 0);
                restrictions.put("maxQuantityPerOrder", 5);
                restrictions.put("description", "中等风险: 无需验证，单次限购5张");
                break;
            default:
                restrictions.put("requireCaptcha", false);
                restrictions.put("captchaDifficulty", "NONE");
                restrictions.put("purchaseCooldownSeconds", 0);
                restrictions.put("maxQuantityPerOrder", 10);
                restrictions.put("description", "低风险: 无限制");
                break;
        }
        return restrictions;
    }
}
