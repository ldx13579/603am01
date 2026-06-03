package com.campus.ticket.service;

import com.campus.ticket.entity.User;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {

    private static final long TOKEN_EXPIRE_MS = 30 * 60 * 1000;

    private final Map<String, TokenInfo> tokenStore = new ConcurrentHashMap<>();

    public String createToken(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(token, new TokenInfo(user.getId(), System.currentTimeMillis()));
        return token;
    }

    public Optional<Long> getUserIdByToken(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }
        TokenInfo info = tokenStore.get(token);
        if (info == null) {
            return Optional.empty();
        }
        if (System.currentTimeMillis() - info.createTime > TOKEN_EXPIRE_MS) {
            tokenStore.remove(token);
            return Optional.empty();
        }
        return Optional.of(info.userId);
    }

    public String refreshToken(String oldToken) {
        if (oldToken == null) {
            return null;
        }
        TokenInfo info = tokenStore.get(oldToken);
        if (info == null) {
            return null;
        }
        if (System.currentTimeMillis() - info.createTime > TOKEN_EXPIRE_MS) {
            tokenStore.remove(oldToken);
            return null;
        }
        tokenStore.remove(oldToken);
        String newToken = UUID.randomUUID().toString().replace("-", "");
        tokenStore.put(newToken, new TokenInfo(info.userId, System.currentTimeMillis()));
        return newToken;
    }

    public void removeToken(String token) {
        if (token != null) {
            tokenStore.remove(token);
        }
    }

    @Scheduled(fixedRate = 60000)
    public void cleanExpiredTokens() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, TokenInfo>> it = tokenStore.entrySet().iterator();
        int count = 0;
        while (it.hasNext()) {
            Map.Entry<String, TokenInfo> entry = it.next();
            if (now - entry.getValue().createTime > TOKEN_EXPIRE_MS) {
                it.remove();
                count++;
            }
        }
        if (count > 0) {
            System.out.println("[令牌清理] 已清除 " + count + " 个过期令牌，当前有效令牌: " + tokenStore.size());
        }
    }

    private static class TokenInfo {
        final Long userId;
        final long createTime;

        TokenInfo(Long userId, long createTime) {
            this.userId = userId;
            this.createTime = createTime;
        }
    }
}
