package dev.theshawa.JobForYouBackend.dto;

import java.time.LocalDateTime;

public record ApiErrorDto(String message, String errorCode, int status, LocalDateTime timestamp) {
}
