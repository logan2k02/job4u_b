package dev.theshawa.JobForYouBackend.dto;

public record LoginResponseDto(
        String accessToken,
        String refreshToken,
        BaseProfileDto profile
) {
}
