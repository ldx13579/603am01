package com.campus.ticket.service;

import com.campus.ticket.config.RiskConfig;
import com.campus.ticket.repository.CancelRecordRepository;
import com.campus.ticket.repository.OrderRepository;
import com.campus.ticket.repository.TransactionLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class RiskAssessmentService {

    public enum RiskLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    private final CancelRecordRepository cancelRecordRepository;
    private final TransactionLogRepository transactionLogRepository;
    private final OrderRepository orderRepository;
    private final RiskConfig riskConfig;

    public RiskAssessmentService(CancelRecordRepository cancelRecordRepository,
                                 TransactionLogRepository transactionLogRepository,
                                 OrderRepository orderRepository,
                                 RiskConfig riskConfig) {
        this.cancelRecordRepository = cancelRecordRepository;
        this.transactionLogRepository = transactionLogRepository;
        this.orderRepository = orderRepository;
        this.riskConfig = riskConfig;
    }

    public Map<String, Object> assessRisk(Long userId) {
        int score = 0;
        Map<String, Object> factors = new HashMap<>();

        RiskConfig.Weights weights = riskConfig.getWeights();
        RiskConfig.Thresholds thresholds = riskConfig.getThresholds();

        LocalDateTime cancelWindowStart = LocalDateTime.now().minusDays(thresholds.getCancelWindowDays());
        LocalDateTime transferWindowStart = LocalDateTime.now().minusDays(thresholds.getTransferWindowDays());

        long recentCancels = cancelRecordRepository.countByUserIdAndCancelledAtAfter(userId, cancelWindowStart);
        factors.put("recentCancels", recentCancels);
        factors.put("cancelWindow", thresholds.getCancelWindowDays() + "d");
        if (recentCancels >= thresholds.getCancelHighCount()) {
            score += weights.getCancel();
        } else if (recentCancels >= thresholds.getCancelMediumCount()) {
            score += weights.getCancel() * 2 / 3;
        } else if (recentCancels >= 1) {
            score += weights.getCancel() / 3;
        }

        long transferSells = transactionLogRepository.countByUserIdAndActionAndCreatedAtAfter(
                userId, "TRANSFER_SOLD", transferWindowStart);
        factors.put("transferSells", transferSells);
        if (transferSells >= thresholds.getTransferSellHighCount()) {
            score += weights.getTransferSell();
        } else if (transferSells >= thresholds.getTransferSellMediumCount()) {
            score += weights.getTransferSell() / 2;
        }

        long recentOrders = transactionLogRepository.countByUserIdAndActionAndCreatedAtAfter(
                userId, "ORDER_CREATE", cancelWindowStart);
        factors.put("ordersCreated", recentOrders);
        if (recentOrders >= thresholds.getOrderHighFrequencyCount()) {
            score += weights.getHighFrequency();
        } else if (recentOrders >= thresholds.getOrderMediumFrequencyCount()) {
            score += weights.getHighFrequency() / 2;
        }

        long blacklistCount = transactionLogRepository.countByUserIdAndAction(userId, "BLACKLIST_APPLIED");
        factors.put("blacklistHistory", blacklistCount);
        if (blacklistCount >= thresholds.getBlacklistHighCount()) {
            score += weights.getBlacklistHistory();
        } else if (blacklistCount >= thresholds.getBlacklistMediumCount()) {
            score += weights.getBlacklistHistory() * 2 / 3;
        } else if (blacklistCount >= 1) {
            score += weights.getBlacklistHistory() / 3;
        }

        if (recentOrders > 0) {
            double cancelRatio = (double) recentCancels / recentOrders;
            factors.put("cancelRatio", Math.round(cancelRatio * 100) + "%");
            if (cancelRatio > thresholds.getCancelRatioHigh()) {
                score += weights.getCancelRatioHigh();
            } else if (cancelRatio > thresholds.getCancelRatioMedium()) {
                score += weights.getCancelRatioMedium();
            }
        }

        RiskConfig.LevelThresholds levels = riskConfig.getLevels();
        RiskLevel level;
        if (score >= levels.getCritical()) {
            level = RiskLevel.CRITICAL;
        } else if (score >= levels.getHigh()) {
            level = RiskLevel.HIGH;
        } else if (score >= levels.getMedium()) {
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
        RiskConfig.LevelRestriction config = riskConfig.getRestrictions().get(level.name());
        if (config != null) {
            restrictions.put("requireCaptcha", config.isRequireCaptcha());
            restrictions.put("captchaDifficulty", config.getCaptchaDifficulty());
            restrictions.put("purchaseCooldownSeconds", config.getPurchaseCooldownSeconds());
            restrictions.put("maxQuantityPerOrder", config.getMaxQuantityPerOrder());
            restrictions.put("description", config.getDescription());
        } else {
            restrictions.put("requireCaptcha", false);
            restrictions.put("captchaDifficulty", "NONE");
            restrictions.put("purchaseCooldownSeconds", 0);
            restrictions.put("maxQuantityPerOrder", 10);
            restrictions.put("description", "低风险: 无限制");
        }
        return restrictions;
    }
}
