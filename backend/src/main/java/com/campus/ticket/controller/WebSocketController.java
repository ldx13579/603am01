package com.campus.ticket.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class WebSocketController {
    private static final Logger log = LoggerFactory.getLogger(WebSocketController.class);

    @MessageMapping("/checkin-ack")
    public void handleAck(@Payload Map<String, Object> ack) {
        log.debug("Received WebSocket ACK for messageId: {}", ack.get("messageId"));
    }
}
