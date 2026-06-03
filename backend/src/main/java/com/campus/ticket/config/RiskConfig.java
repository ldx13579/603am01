package com.campus.ticket.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "risk")
public class RiskConfig {

    private Weights weights = new Weights();
    private Thresholds thresholds = new Thresholds();
    private LevelThresholds levels = new LevelThresholds();
    private Map<String, LevelRestriction> restrictions = new HashMap<>();

    public RiskConfig() {
        restrictions.put("LOW", new LevelRestriction(false, "NONE", 0, 10, "低风险: 无限制"));
        restrictions.put("MEDIUM", new LevelRestriction(false, "LOW", 0, 5, "中等风险: 单次限购5张"));
        restrictions.put("HIGH", new LevelRestriction(true, "MEDIUM", 60, 2, "高风险: 需要验证，购买间隔1分钟，单次限购2张"));
        restrictions.put("CRITICAL", new LevelRestriction(true, "HIGH", 300, 1, "极高风险: 需要高难度验证，购买间隔5分钟，单次限购1张"));
    }

    public Weights getWeights() { return weights; }
    public void setWeights(Weights weights) { this.weights = weights; }
    public Thresholds getThresholds() { return thresholds; }
    public void setThresholds(Thresholds thresholds) { this.thresholds = thresholds; }
    public LevelThresholds getLevels() { return levels; }
    public void setLevels(LevelThresholds levels) { this.levels = levels; }
    public Map<String, LevelRestriction> getRestrictions() { return restrictions; }
    public void setRestrictions(Map<String, LevelRestriction> restrictions) { this.restrictions = restrictions; }

    public static class Weights {
        private int cancel = 30;
        private int transferSell = 10;
        private int highFrequency = 20;
        private int blacklistHistory = 25;
        private int cancelRatioHigh = 15;
        private int cancelRatioMedium = 8;

        public int getCancel() { return cancel; }
        public void setCancel(int cancel) { this.cancel = cancel; }
        public int getTransferSell() { return transferSell; }
        public void setTransferSell(int transferSell) { this.transferSell = transferSell; }
        public int getHighFrequency() { return highFrequency; }
        public void setHighFrequency(int highFrequency) { this.highFrequency = highFrequency; }
        public int getBlacklistHistory() { return blacklistHistory; }
        public void setBlacklistHistory(int blacklistHistory) { this.blacklistHistory = blacklistHistory; }
        public int getCancelRatioHigh() { return cancelRatioHigh; }
        public void setCancelRatioHigh(int cancelRatioHigh) { this.cancelRatioHigh = cancelRatioHigh; }
        public int getCancelRatioMedium() { return cancelRatioMedium; }
        public void setCancelRatioMedium(int cancelRatioMedium) { this.cancelRatioMedium = cancelRatioMedium; }
    }

    public static class Thresholds {
        private int cancelHighCount = 5;
        private int cancelMediumCount = 3;
        private int transferSellHighCount = 10;
        private int transferSellMediumCount = 5;
        private int orderHighFrequencyCount = 20;
        private int orderMediumFrequencyCount = 10;
        private int blacklistHighCount = 3;
        private int blacklistMediumCount = 2;
        private double cancelRatioHigh = 0.5;
        private double cancelRatioMedium = 0.3;
        private int cancelWindowDays = 7;
        private int transferWindowDays = 30;

        public int getCancelHighCount() { return cancelHighCount; }
        public void setCancelHighCount(int cancelHighCount) { this.cancelHighCount = cancelHighCount; }
        public int getCancelMediumCount() { return cancelMediumCount; }
        public void setCancelMediumCount(int cancelMediumCount) { this.cancelMediumCount = cancelMediumCount; }
        public int getTransferSellHighCount() { return transferSellHighCount; }
        public void setTransferSellHighCount(int transferSellHighCount) { this.transferSellHighCount = transferSellHighCount; }
        public int getTransferSellMediumCount() { return transferSellMediumCount; }
        public void setTransferSellMediumCount(int transferSellMediumCount) { this.transferSellMediumCount = transferSellMediumCount; }
        public int getOrderHighFrequencyCount() { return orderHighFrequencyCount; }
        public void setOrderHighFrequencyCount(int orderHighFrequencyCount) { this.orderHighFrequencyCount = orderHighFrequencyCount; }
        public int getOrderMediumFrequencyCount() { return orderMediumFrequencyCount; }
        public void setOrderMediumFrequencyCount(int orderMediumFrequencyCount) { this.orderMediumFrequencyCount = orderMediumFrequencyCount; }
        public int getBlacklistHighCount() { return blacklistHighCount; }
        public void setBlacklistHighCount(int blacklistHighCount) { this.blacklistHighCount = blacklistHighCount; }
        public int getBlacklistMediumCount() { return blacklistMediumCount; }
        public void setBlacklistMediumCount(int blacklistMediumCount) { this.blacklistMediumCount = blacklistMediumCount; }
        public double getCancelRatioHigh() { return cancelRatioHigh; }
        public void setCancelRatioHigh(double cancelRatioHigh) { this.cancelRatioHigh = cancelRatioHigh; }
        public double getCancelRatioMedium() { return cancelRatioMedium; }
        public void setCancelRatioMedium(double cancelRatioMedium) { this.cancelRatioMedium = cancelRatioMedium; }
        public int getCancelWindowDays() { return cancelWindowDays; }
        public void setCancelWindowDays(int cancelWindowDays) { this.cancelWindowDays = cancelWindowDays; }
        public int getTransferWindowDays() { return transferWindowDays; }
        public void setTransferWindowDays(int transferWindowDays) { this.transferWindowDays = transferWindowDays; }
    }

    public static class LevelThresholds {
        private int critical = 70;
        private int high = 50;
        private int medium = 30;

        public int getCritical() { return critical; }
        public void setCritical(int critical) { this.critical = critical; }
        public int getHigh() { return high; }
        public void setHigh(int high) { this.high = high; }
        public int getMedium() { return medium; }
        public void setMedium(int medium) { this.medium = medium; }
    }

    public static class LevelRestriction {
        private boolean requireCaptcha;
        private String captchaDifficulty;
        private int purchaseCooldownSeconds;
        private int maxQuantityPerOrder;
        private String description;

        public LevelRestriction() {}

        public LevelRestriction(boolean requireCaptcha, String captchaDifficulty,
                                int purchaseCooldownSeconds, int maxQuantityPerOrder, String description) {
            this.requireCaptcha = requireCaptcha;
            this.captchaDifficulty = captchaDifficulty;
            this.purchaseCooldownSeconds = purchaseCooldownSeconds;
            this.maxQuantityPerOrder = maxQuantityPerOrder;
            this.description = description;
        }

        public boolean isRequireCaptcha() { return requireCaptcha; }
        public void setRequireCaptcha(boolean requireCaptcha) { this.requireCaptcha = requireCaptcha; }
        public String getCaptchaDifficulty() { return captchaDifficulty; }
        public void setCaptchaDifficulty(String captchaDifficulty) { this.captchaDifficulty = captchaDifficulty; }
        public int getPurchaseCooldownSeconds() { return purchaseCooldownSeconds; }
        public void setPurchaseCooldownSeconds(int purchaseCooldownSeconds) { this.purchaseCooldownSeconds = purchaseCooldownSeconds; }
        public int getMaxQuantityPerOrder() { return maxQuantityPerOrder; }
        public void setMaxQuantityPerOrder(int maxQuantityPerOrder) { this.maxQuantityPerOrder = maxQuantityPerOrder; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
