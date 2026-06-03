package com.campus.ticket.controller;

import com.campus.ticket.service.BlacklistService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/blacklist")
public class BlacklistController {
    private final BlacklistService blacklistService;

    public BlacklistController(BlacklistService blacklistService) {
        this.blacklistService = blacklistService;
    }

    @GetMapping("/status")
    public ResponseEntity<?> getStatus(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(blacklistService.getStatus(currentUserId));
    }

    @PostMapping("/captcha")
    public ResponseEntity<?> getCaptcha(HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        try {
            Map<String, Object> captcha = blacklistService.generateCaptcha(currentUserId);
            return ResponseEntity.ok(captcha);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyCaptcha(@RequestBody Map<String, String> body, HttpServletRequest request) {
        Long currentUserId = (Long) request.getAttribute("currentUserId");
        String captchaId = body.get("captchaId");
        String answer = body.get("answer");

        if (captchaId == null || answer == null) {
            return ResponseEntity.badRequest().body("请提供验证码ID和答案");
        }

        boolean success = blacklistService.verifyCaptcha(currentUserId, captchaId, answer);
        if (success) {
            return ResponseEntity.ok("验证通过，已解除限制");
        } else {
            return ResponseEntity.badRequest().body("验证失败，请重试");
        }
    }
}
