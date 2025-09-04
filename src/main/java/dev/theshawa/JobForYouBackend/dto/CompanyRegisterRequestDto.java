package dev.theshawa.JobForYouBackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import org.hibernate.validator.constraints.Length;

@Builder
public record CompanyRegisterRequestDto(
        @NotBlank String name,
        @NotBlank String location,
        @NotBlank String description,
        @Email @NotBlank String email,
        @NotBlank @Length(min = 6) String password
) {
}
