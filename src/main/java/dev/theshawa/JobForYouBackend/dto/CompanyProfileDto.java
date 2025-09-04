package dev.theshawa.JobForYouBackend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record CompanyProfileDto(
        UUID id,
        String name,
        String location,
        String description,
        String email,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) implements BaseProfileDto {
}
