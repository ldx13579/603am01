package com.campus.ticket.service;

import com.campus.ticket.dto.CheckinStatsDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MessageReliabilityService {
    private static final Logger log = LoggerFactory.getLogger(MessageReliabilityService.class);
    private static final long ACK_TIMEOUT_MS = 5000;
    private static final int MAX_RESEND_ATTEMPTS = 3;

    private final SimpMessagingTemplate messagingTemplate;
    private final ConcurrentHashMap<Long, PendingMessage> pendingMessages = new ConcurrentHashMap<>();

    public MessageReliabilityService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void sendWithAck(String destination, CheckinStatsDTO stats) {
        long messageId = stats.getMessageId();
        PendingMessage pending = new PendingMessage(destination, stats, System.currentTimeMillis(), 0);
        pendingMessages.put(messageId, pending);
        messagingTemplate.convertAndSend(destination, stats);
        log.debug("Sent message {} to {}, awaiting ACK", messageId, destination);
    }

    public void confirmAck(long messageId) {
        PendingMessage removed = pendingMessages.remove(messageId);
        if (removed != null) {
            log.debug("ACK confirmed for messageId: {}", messageId);
        }
    }

    @Scheduled(fixedRate = 2000)
    public void checkPendingMessages() {
        long now = System.currentTimeMillis();
        pendingMessages.forEach((messageId, pending) -> {
            if (now - pending.sentAt > ACK_TIMEOUT_MS) {
                if (pending.attempts >= MAX_RESEND_ATTEMPTS) {
                    log.warn("Message {} exceeded max resend attempts, discarding", messageId);
                    pendingMessages.remove(messageId);
                } else {
                    pending.attempts++;
                    pending.sentAt = now;
                    log.info("Resending message {} to {} (attempt {})", messageId, pending.destination, pending.attempts);
                    try {
                        messagingTemplate.convertAndSend(pending.destination, pending.stats);
                    } catch (Exception e) {
                        log.warn("Resend failed for message {}: {}", messageId, e.getMessage());
                    }
                }
            }
        });
    }

    private static class PendingMessage {
        final String destination;
        final CheckinStatsDTO stats;
        volatile long sentAt;
        volatile int attempts;

        PendingMessage(String destination, CheckinStatsDTO stats, long sentAt, int attempts) {
            this.destination = destination;
            this.stats = stats;
            this.sentAt = sentAt;
            this.attempts = attempts;
        }
    }
}
