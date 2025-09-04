package dev.theshawa.JobForYouBackend.service;

import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;

public interface JwtService {
    String generateAccessToken(String email, UserRoleEnum role);

    String generateRefreshToken(String email, UserRoleEnum roles);

    Boolean isTokenValid(String token, String email);

    UserRoleEnum extractRoleFromToken(String token);

    String extractEmailFromToken(String token);
}
