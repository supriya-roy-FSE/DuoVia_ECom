package com.staysmart.stay_smart.security;

import com.staysmart.stay_smart.entity.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthSessionService {

    private final Map<String, AuthSession> sessions = new ConcurrentHashMap<>();
    private final long tokenTtlMinutes;

    public AuthSessionService(@Value("${staysmart.auth.token-ttl-minutes:120}") long tokenTtlMinutes) {
        this.tokenTtlMinutes = tokenTtlMinutes;
    }

    public String createUserSession(UserEntity user) {
        String subject = user.getUserId() == null ? "user" : user.getUserId();
        Long userSkSeq = user.getUserSkSeq();
        return createSession(subject, userSkSeq, "USER");
    }

    public String createAdminSession(String username) {
        String subject = (username == null || username.isBlank()) ? "admin" : username;
        return createSession(subject, null, "ADMIN");
    }

    public Optional<AuthSession> resolve(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }

        AuthSession session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }

        if (session.isExpired()) {
            sessions.remove(token);
            return Optional.empty();
        }

        return Optional.of(session);
    }

    private String createSession(String subject, Long userSkSeq, String role) {
        String token = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plusSeconds(tokenTtlMinutes * 60);
        AuthSession session = new AuthSession(token, subject, userSkSeq, role, expiresAt);
        sessions.put(token, session);
        return token;
    }
}
