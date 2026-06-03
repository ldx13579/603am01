package com.campus.ticket.controller;

import com.campus.ticket.entity.User;
import com.campus.ticket.service.TokenService;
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
    private final TokenService tokenService;

    public AuthController(UserService userService, TokenService tokenService) {
        this.userService = userService;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        Optional<User> user = userService.login(username, password);
        if (user.isPresent()) {
            String token = tokenService.createToken(user.get());
            Map<String, Object> result = new HashMap<>();
            result.put("token", token);
            result.put("userId", user.get().getId());
            result.put("username", user.get().getUsername());
            result.put("role", user.get().getRole());
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.status(401).body("用户名或密码错误");
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String role = body.get("role");
        String email = body.get("email");

        if (username == null || username.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("用户名不能为空");
        }
        if (username.length() < 3 || username.length() > 20) {
            return ResponseEntity.badRequest().body("用户名长度需为3-20个字符");
        }
        if (password == null || password.length() < 6) {
            return ResponseEntity.badRequest().body("密码长度不能少于6位");
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            return ResponseEntity.badRequest().body("密码必须包含字母和数字");
        }
        if (userService.existsByUsername(username)) {
            return ResponseEntity.badRequest().body("用户名已存在");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(password);
        user.setRole(role != null ? role : "BUYER");
        user.setEmail(email);

        User saved = userService.register(user);
        Map<String, Object> result = new HashMap<>();
        result.put("userId", saved.getId());
        result.put("username", saved.getUsername());
        result.put("role", saved.getRole());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            tokenService.removeToken(authHeader.substring(7));
        }
        return ResponseEntity.ok("已退出登录");
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("令牌不存在");
        }
        String oldToken = authHeader.substring(7);
        String newToken = tokenService.refreshToken(oldToken);
        if (newToken == null) {
            return ResponseEntity.status(401).body("令牌已过期，请重新登录");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("token", newToken);
        return ResponseEntity.ok(result);
    }
}
