package com.campus.ticket.controller;

import com.campus.ticket.service.MessageReliabilityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class WebSocketController {
    private static final Logger log = LoggerFactory.getLogger(WebSocketController.class);
    private final MessageReliabilityService reliabilityService;

    public WebSocketController(MessageReliabilityService reliabilityService) {
        this.reliabilityService = reliabilityService;
    }

    @MessageMapping("/checkin-ack")
    public void handleAck(@Payload Map<String, Object> ack) {
        Object msgId = ack.get("messageId");
        if (msgId != null) {
            long messageId = msgId instanceof Number ? ((Number) msgId).longValue() : Long.parseLong(msgId.toString());
            reliabilityService.confirmAck(messageId);
            log.debug("Received ACK for messageId: {}", messageId);
        }
    }
}
