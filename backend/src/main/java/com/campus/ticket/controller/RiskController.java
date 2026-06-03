package com.campus.ticket.controller;

import com.campus.ticket.service.RiskAssessmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/risk")
public class RiskController {
    private final RiskAssessmentService riskAssessmentService;

    public RiskController(RiskAssessmentService riskAssessmentService) {
        this.riskAssessmentService = riskAssessmentService;
    }

    @GetMapping("/assess")
    public ResponseEntity<?> assessMyRisk(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        Map<String, Object> assessment = riskAssessmentService.assessRisk(currentUserId);
        return ResponseEntity.ok(assessment);
    }

    @GetMapping("/assess/{userId}")
    public ResponseEntity<?> assessUserRisk(@PathVariable Long userId) {
        Map<String, Object> assessment = riskAssessmentService.assessRisk(userId);
        return ResponseEntity.ok(assessment);
    }
}
