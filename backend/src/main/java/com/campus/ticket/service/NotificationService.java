package com.campus.ticket.service;

import com.campus.ticket.dto.UserNotificationDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyUser(Long userId, String type, String title, String message) {
        UserNotificationDTO dto = new UserNotificationDTO(userId, type, title, message);
        String destination = "/topic/user-notify/" + userId;
        try {
            messagingTemplate.convertAndSend(destination, dto);
            log.info("Pushed notification to user {}: [{}] {}", userId, type, title);
        } catch (Exception e) {
            log.warn("Failed to push notification to user {}: {}", userId, e.getMessage());
        }
    }

    public void notifyBlacklistLifted(Long userId) {
        notifyUser(userId, "BLACKLIST_LIFTED", "购票限制已解除",
                "您已通过验证，购票权限已恢复。请注意合理购票，避免频繁取消。");
    }

    public void notifyBlacklistApplied(Long userId, long cancelCount) {
        notifyUser(userId, "BLACKLIST_APPLIED", "购票权限受限",
                "您近7天内已取消" + cancelCount + "次订单，购票前需通过安全验证。");
    }

    public void notifyTransferSold(Long sellerId, String orderNo, String price) {
        notifyUser(sellerId, "TRANSFER_SOLD", "转让票已售出",
                "您的票（订单号:" + orderNo + "）已成功售出，成交价¥" + price + "。");
    }

    public void notifyTransferBought(Long buyerId, String newOrderNo) {
        notifyUser(buyerId, "TRANSFER_BOUGHT", "转让票购买成功",
                "您已成功购买转让票，新订单号:" + newOrderNo + "，请凭新二维码入场。");
    }
}
