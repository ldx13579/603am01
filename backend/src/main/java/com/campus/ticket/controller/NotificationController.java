package com.campus.ticket.controller;

import com.campus.ticket.entity.Notification;
import com.campus.ticket.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/unread")
    public ResponseEntity<?> getUnread(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        List<Notification> unread = notificationService.getUnreadNotifications(currentUserId);
        Map<String, Object> result = new HashMap<>();
        result.put("notifications", unread);
        result.put("unreadCount", unread.size());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        long count = notificationService.getUnreadCount(currentUserId);
        Map<String, Object> result = new HashMap<>();
        result.put("unreadCount", count);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/mark-read")
    public ResponseEntity<?> markAsRead(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        @SuppressWarnings("unchecked")
        List<Number> ids = (List<Number>) body.get("ids");
        if (ids != null && !ids.isEmpty()) {
            List<Long> longIds = new java.util.ArrayList<>();
            for (Number n : ids) {
                longIds.add(n.longValue());
            }
            notificationService.markAsRead(currentUserId, longIds);
        }
        return ResponseEntity.ok("已标记已读");
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<?> markAllAsRead(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        notificationService.markAllAsRead(currentUserId);
        return ResponseEntity.ok("已全部标记已读");
    }
}
