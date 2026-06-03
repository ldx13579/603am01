package com.campus.ticket.service;

import com.campus.ticket.entity.TransactionLog;
import com.campus.ticket.repository.TransactionLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditService {
    private final TransactionLogRepository transactionLogRepository;

    public AuditService(TransactionLogRepository transactionLogRepository) {
        this.transactionLogRepository = transactionLogRepository;
    }

    public void log(Long userId, String action, Long orderId, Long relatedId, String detail) {
        TransactionLog log = new TransactionLog(userId, action, orderId, relatedId, detail);
        transactionLogRepository.save(log);
    }

    public void logOrderCreate(Long userId, Long orderId, String orderNo, String amount) {
        log(userId, "ORDER_CREATE", orderId, null,
                "创建订单 " + orderNo + "，金额¥" + amount);
    }

    public void logPayment(Long userId, Long orderId, String orderNo, String amount) {
        log(userId, "PAYMENT", orderId, null,
                "支付订单 " + orderNo + "，金额¥" + amount);
    }

    public void logOrderCancel(Long userId, Long orderId, String orderNo, String reason) {
        log(userId, "ORDER_CANCEL", orderId, null,
                "取消订单 " + orderNo + "，原因: " + reason);
    }

    public void logTransferList(Long userId, Long orderId, Long listingId, String price) {
        log(userId, "TRANSFER_LIST", orderId, listingId,
                "挂牌转让，挂单ID:" + listingId + "，价格¥" + price);
    }

    public void logTransferBuy(Long buyerId, Long newOrderId, Long listingId, String price) {
        log(buyerId, "TRANSFER_BUY", newOrderId, listingId,
                "购买转让票，挂单ID:" + listingId + "，价格¥" + price);
    }

    public void logTransferSold(Long sellerId, Long originalOrderId, Long listingId, String price) {
        log(sellerId, "TRANSFER_SOLD", originalOrderId, listingId,
                "转让票售出，挂单ID:" + listingId + "，价格¥" + price);
    }

    public void logCheckin(Long userId, Long orderId, String orderNo) {
        log(userId, "CHECKIN", orderId, null, "签到成功，订单号:" + orderNo);
    }

    public void logBlacklistApplied(Long userId, long cancelCount) {
        log(userId, "BLACKLIST_APPLIED", null, null,
                "加入黑名单，7天内取消" + cancelCount + "次");
    }

    public void logBlacklistLifted(Long userId) {
        log(userId, "BLACKLIST_LIFTED", null, null, "通过验证，解除黑名单");
    }

    public List<TransactionLog> getUserLogs(Long userId) {
        return transactionLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<TransactionLog> getOrderLogs(Long orderId) {
        return transactionLogRepository.findByOrderId(orderId);
    }

    public List<TransactionLog> getUserLogsByTimeRange(Long userId, LocalDateTime start, LocalDateTime end) {
        return transactionLogRepository.findByUserIdAndCreatedAtBetween(userId, start, end);
    }
}
