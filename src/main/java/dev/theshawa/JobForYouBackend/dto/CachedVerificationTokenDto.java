package dev.theshawa.JobForYouBackend.dto;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

public record CachedVerificationTokenDto(
        String tokenHash,
        LocalDateTime createdAt
) {
    public static String generateRandomToken() {
        byte[] randomBytes = new byte[32]; // 256-bit token
        new SecureRandom().nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}
