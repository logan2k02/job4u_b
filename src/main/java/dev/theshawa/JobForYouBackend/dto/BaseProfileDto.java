package dev.theshawa.JobForYouBackend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public sealed interface BaseProfileDto permits CompanyProfileDto, JobSeekerProfileDto {
    UUID id();

    String email();

    LocalDateTime createdAt();

    LocalDateTime updatedAt();
}
