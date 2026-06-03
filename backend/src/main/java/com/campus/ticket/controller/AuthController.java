package com.campus.ticket.controller;

import com.campus.ticket.entity.User;
import com.campus.ticket.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        Optional<User> user = userService.login(username, password);
        if (user.isPresent()) {
            Map<String, Object> result = new HashMap<>();
            result.put("id", user.get().getId());
            result.put("username", user.get().getUsername());
            result.put("role", user.get().getRole());
            result.put("email", user.get().getEmail());
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.status(401).body("用户名或密码错误");
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        try {
            User saved = userService.register(user);
            Map<String, Object> result = new HashMap<>();
            result.put("id", saved.getId());
            result.put("username", saved.getUsername());
            result.put("role", saved.getRole());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("注册失败: " + e.getMessage());
        }
    }
}
