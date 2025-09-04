package dev.theshawa.JobForYouBackend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.Length;

public record ResetPasswordRequestDto(
        @NotBlank @Email String email,
        @NotBlank @Length(min = 6) String password,
        @NotBlank String token
) {
}
