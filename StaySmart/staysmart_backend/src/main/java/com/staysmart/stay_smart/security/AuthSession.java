package com.staysmart.stay_smart.security;

import java.time.Instant;

public record AuthSession(
        String token,
        String subject,
        Long userSkSeq,
        String role,
        Instant expiresAt
) {
    public boolean isExpired() {
        return expiresAt == null || Instant.now().isAfter(expiresAt);
    }
}
