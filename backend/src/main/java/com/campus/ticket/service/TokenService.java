package com.campus.ticket.service;

import com.campus.ticket.entity.User;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {
    private final Map<String, Long> tokenToUserId = new ConcurrentHashMap<>();

    public String createToken(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenToUserId.put(token, user.getId());
        return token;
    }

    public Optional<Long> getUserIdByToken(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        Long userId = tokenToUserId.get(token);
        return Optional.ofNullable(userId);
    }

    public void removeToken(String token) {
        if (token != null) {
            tokenToUserId.remove(token);
        }
    }
}
