package dev.theshawa.JobForYouBackend.controller;

import dev.theshawa.JobForYouBackend.dto.*;
import dev.theshawa.JobForYouBackend.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/company/register")
    public ResponseEntity<RegisterResponseDto> companyRegister(@RequestBody @Valid CompanyRegisterRequestDto registerRequest) {
        RegisterResponseDto registerResponse = authService.companyRegister(registerRequest);
        return ResponseEntity.status(HttpStatus.OK).body(registerResponse);
    }

    @PostMapping("/job-seeker/register")
    public ResponseEntity<RegisterResponseDto> jobSeekerRegister(@RequestBody @Valid JobSeekerRegisterRequestDto registerRequest) {
        RegisterResponseDto registerResponse = authService.jobSeekerRegister(registerRequest);
        return ResponseEntity.status(HttpStatus.OK).body(registerResponse);
    }

    @PostMapping({
            "/company/send-verification/{email}",
            "/job-seeker/send-verification/{email}"
    })
    public ResponseEntity<ActionPerformedResponseDto> sendVerification(@PathVariable String email) {
        ActionPerformedResponseDto response = authService.sendVerificationEmail(email);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/company/verify-email")
    public ResponseEntity<ActionPerformedResponseDto> companyVerifyEmail(@RequestBody @Valid VerifyEmailRequestDto verifyEmailRequest) {
        ActionPerformedResponseDto response = authService.companyVerifyEmail(verifyEmailRequest);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/job-seeker/verify-email")
    public ResponseEntity<ActionPerformedResponseDto> jobSeekerVerifyEmail(@RequestBody @Valid VerifyEmailRequestDto verifyEmailRequest) {
        ActionPerformedResponseDto response = authService.jobSeekerVerifyEmail(verifyEmailRequest);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/company/login")
    public ResponseEntity<LoginResponseDto> companyLogin(@RequestBody @Valid LoginRequestDto loginRequest, HttpServletResponse response) {
        LoginResponseDto loginResponse = authService.companyLogin(loginRequest);

        Cookie cookie = new Cookie("companyRefreshToken", loginResponse.refreshToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/company/refresh-token");
        cookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(cookie);

        LoginResponseDto finalLoginResponse = new LoginResponseDto(
                loginResponse.accessToken(), null, loginResponse.profile()
        );

        return ResponseEntity.ok(finalLoginResponse);
    }

    @PostMapping("/job-seeker/login")
    public ResponseEntity<LoginResponseDto> jobSeekerLogin(@RequestBody @Valid LoginRequestDto loginRequest, HttpServletResponse response) {
        LoginResponseDto loginResponse = authService.jobSeekerLogin(loginRequest);

        Cookie cookie = new Cookie("jobSeekerRefreshToken", loginResponse.refreshToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/job-seeker/refresh-token");
        cookie.setMaxAge(7 * 24 * 60 * 60);
        response.addCookie(cookie);

        LoginResponseDto finalLoginResponse = new LoginResponseDto(
                loginResponse.accessToken(), null, loginResponse.profile()
        );

        return ResponseEntity.ok(finalLoginResponse);
    }

    @PostMapping("/company/logout")
    public ResponseEntity<Void> companyLogout(HttpServletResponse response) {
        Cookie cookie = new Cookie("companyRefreshToken", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/company/refresh-token");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/job-seeker/logout")
    public ResponseEntity<Void> jobSeekerLogout(HttpServletResponse response) {
        Cookie cookie = new Cookie("jobSeekerRefreshToken", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/job-seeker/refresh-token");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/company/reset-password-request/{email}")
    public ResponseEntity<ActionPerformedResponseDto> companyResetPasswordRequest(@PathVariable String email) {
        ActionPerformedResponseDto response = authService.companyResetPasswordRequest(email);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/job-seeker/reset-password-request/{email}")
    public ResponseEntity<ActionPerformedResponseDto> jobSeekerResetPasswordRequest(@PathVariable String email) {
        ActionPerformedResponseDto response = authService.jobSeekerResetPasswordRequest(email);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/company/reset-password")
    public ResponseEntity<ActionPerformedResponseDto> companyResetPassword(@RequestBody @Valid ResetPasswordRequestDto resetPasswordRequest) {
        ActionPerformedResponseDto response = authService.companyResetPassword(resetPasswordRequest);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/job-seeker/reset-password")
    public ResponseEntity<ActionPerformedResponseDto> jobSeekerResetPassword(@RequestBody @Valid ResetPasswordRequestDto resetPasswordRequest) {
        ActionPerformedResponseDto response = authService.jobSeekerResetPassword(resetPasswordRequest);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
