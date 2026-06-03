package com.campus.ticket.controller;

import com.campus.ticket.entity.TransactionLog;
import com.campus.ticket.service.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/my")
    public List<TransactionLog> getMyLogs(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        return auditService.getUserLogs(currentUserId);
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getOrderLogs(@PathVariable Long orderId, HttpServletRequest request) {
        List<TransactionLog> logs = auditService.getOrderLogs(orderId);
        return ResponseEntity.ok(logs);
    }
}
