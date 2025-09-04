package dev.theshawa.JobForYouBackend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record JobSeekerProfileDto(
        UUID id,
        String firstName,
        String lastName,
        String email,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) implements BaseProfileDto {
}
