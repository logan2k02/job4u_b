package dev.theshawa.JobForYouBackend.service;

import dev.theshawa.JobForYouBackend.dto.*;

public interface AuthService {
    RegisterResponseDto companyRegister(CompanyRegisterRequestDto registerRequest);

    ActionPerformedResponseDto sendVerificationEmail(String email);

    ActionPerformedResponseDto companyVerifyEmail(VerifyEmailRequestDto verifyEmailRequest);

    LoginResponseDto companyLogin(LoginRequestDto loginRequest);

    RegisterResponseDto jobSeekerRegister(JobSeekerRegisterRequestDto registerRequest);

    ActionPerformedResponseDto jobSeekerVerifyEmail(VerifyEmailRequestDto verifyEmailRequest);

    LoginResponseDto jobSeekerLogin(LoginRequestDto loginRequest);

    ActionPerformedResponseDto jobSeekerResetPasswordRequest(String email);

    ActionPerformedResponseDto companyResetPasswordRequest(String email);

    ActionPerformedResponseDto companyResetPassword(ResetPasswordRequestDto resetPasswordRequest);

    ActionPerformedResponseDto jobSeekerResetPassword(ResetPasswordRequestDto resetPasswordRequest);
}
