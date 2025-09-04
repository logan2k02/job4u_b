package dev.theshawa.JobForYouBackend.service.impl;

import dev.theshawa.JobForYouBackend.config.CacheConfig;
import dev.theshawa.JobForYouBackend.dto.*;
import dev.theshawa.JobForYouBackend.entity.CompanyProfileEntity;
import dev.theshawa.JobForYouBackend.entity.JobSeekerProfileEntity;
import dev.theshawa.JobForYouBackend.entity.UserCredentialEntity;
import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;
import dev.theshawa.JobForYouBackend.exception.ApiException;
import dev.theshawa.JobForYouBackend.exception.BadRequestException;
import dev.theshawa.JobForYouBackend.exception.ResourceNotFoundException;
import dev.theshawa.JobForYouBackend.mapper.ProfileMapper;
import dev.theshawa.JobForYouBackend.repository.UserCredentialRepository;
import dev.theshawa.JobForYouBackend.service.AuthService;
import dev.theshawa.JobForYouBackend.service.CacheService;
import dev.theshawa.JobForYouBackend.service.EmailService;
import dev.theshawa.JobForYouBackend.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.function.BiFunction;

@Service
@RequiredArgsConstructor
@Log
public class AuthServiceImpl implements AuthService {
    private final JwtService jwtService;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileMapper profileMapper;
    private final EmailService emailService;
    private final CacheService cacheService;

    @Value("${app.email-verification-expiring-duration}")
    private int emailVerificationExpiringDuration; // in minutes

    @Value("${app.reset-password-verification-expiring-duration}")
    private int resetPasswordVerificationExpiringDuration; // in minutes

    @Override
    public RegisterResponseDto companyRegister(CompanyRegisterRequestDto registerRequest) {
        return handleRegistration(
                registerRequest.email(),
                UserRoleEnum.COMPANY,
                registerRequest,
                CompanyRegisterRequestDto.class,
                (req, user) -> CompanyProfileEntity.builder()
                        .name(req.name())
                        .location(req.location())
                        .description(req.description())
                        .userCredential(user)
                        .build()
        );
    }

    @Override
    public RegisterResponseDto jobSeekerRegister(JobSeekerRegisterRequestDto registerRequest) {
        return handleRegistration(
                registerRequest.email(),
                UserRoleEnum.JOB_SEEKER,
                registerRequest,
                JobSeekerRegisterRequestDto.class,
                (req, user) -> JobSeekerProfileEntity.builder()
                        .firstName(req.firstName())
                        .lastName(req.lastName())
                        .userCredential(user)
                        .build()
        );
    }

    @Override
    public ActionPerformedResponseDto sendVerificationEmail(String email) {
        final Optional<CachedVerificationTokenDto> cachedEmailVerificationToken = cacheService.getFromCache(
                CacheConfig.EMAIL_VERIFICATION_CACHE_NAME,
                email,
                CachedVerificationTokenDto.class
        );

        if (cachedEmailVerificationToken.isPresent()) {
            long waitDuration = emailVerificationExpiringDuration - Duration.between(LocalDateTime.now(), cachedEmailVerificationToken.get().createdAt()).toMinutes();
            return new ActionPerformedResponseDto(
                    false,
                    "Verification email has been sent already. Please wait for " + waitDuration + " minute(s) to request another one."
            );
        }

        final String generatedToken = CachedVerificationTokenDto.generateRandomToken();

        try {
            emailService.sendEmail(email, "Verify your Email", generatedToken);
        } catch (Exception e) {
            throw new ApiException("email_send_error", "Failed to send email due to an error: " + e.getMessage());
        }

        CachedVerificationTokenDto newCachedEmailVerificationToken = new CachedVerificationTokenDto(
                BCrypt.hashpw(generatedToken, BCrypt.gensalt()),
                LocalDateTime.now()
        );

        cacheService.putInCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, email, newCachedEmailVerificationToken);

        return new ActionPerformedResponseDto(
                true,
                "Verification email has been sent. Please check your mailbox."
        );
    }

    @Override
    public ActionPerformedResponseDto companyVerifyEmail(VerifyEmailRequestDto verifyEmailRequest) {
        return handleVerifyEmail(
                verifyEmailRequest,
                CompanyRegisterRequestDto.class,
                UserRoleEnum.COMPANY,
                (registerDto, user) -> CompanyProfileEntity.builder()
                        .name(registerDto.name())
                        .location(registerDto.location())
                        .description(registerDto.description())
                        .userCredential(user)
                        .build()
        );
    }

    @Override
    public ActionPerformedResponseDto jobSeekerVerifyEmail(VerifyEmailRequestDto verifyEmailRequest) {
        return handleVerifyEmail(
                verifyEmailRequest,
                JobSeekerRegisterRequestDto.class,
                UserRoleEnum.JOB_SEEKER,
                (registerDto, user) -> JobSeekerProfileEntity.builder()
                        .firstName(registerDto.firstName())
                        .lastName(registerDto.lastName())
                        .userCredential(user)
                        .build()
        );
    }

    @Override
    public LoginResponseDto companyLogin(LoginRequestDto loginRequest) {
        return handleLogin(loginRequest, UserRoleEnum.COMPANY);
    }

    @Override
    public LoginResponseDto jobSeekerLogin(LoginRequestDto loginRequest) {
        return handleLogin(loginRequest, UserRoleEnum.JOB_SEEKER);
    }

    @Override
    public ActionPerformedResponseDto companyResetPasswordRequest(String email) {
        return handleResetPasswordRequest(email, UserRoleEnum.COMPANY);
    }

    @Override
    public ActionPerformedResponseDto jobSeekerResetPasswordRequest(String email) {
        return handleResetPasswordRequest(email, UserRoleEnum.JOB_SEEKER);
    }

    @Override
    public ActionPerformedResponseDto companyResetPassword(ResetPasswordRequestDto resetPasswordRequest) {
        return handleResetPassword(resetPasswordRequest, UserRoleEnum.COMPANY);
    }

    @Override
    public ActionPerformedResponseDto jobSeekerResetPassword(ResetPasswordRequestDto resetPasswordRequest) {
        return handleResetPassword(resetPasswordRequest, UserRoleEnum.JOB_SEEKER);
    }

    private ActionPerformedResponseDto handleResetPasswordRequest(String email, UserRoleEnum role) {
        Optional<UserCredentialEntity> userCredentialOpt = userCredentialRepository.findByEmail(email);
        if (userCredentialOpt.isEmpty()) {
            throw new BadRequestException("user_credentials_not_found", "Failed to find the profile with given email. Please consider registering.");
        }

        if (!userCredentialOpt.get().getRoles().contains(role)) {
            throw new BadRequestException(
                    "invalid_role",
                    "Unable to identify profile as a " + (role.equals(UserRoleEnum.COMPANY) ? "company" : "user") + " profile. Please consider registering."
            );
        }

        Optional<CachedVerificationTokenDto> cachedEmailVerificationOpt = cacheService.getFromCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                email,
                CachedVerificationTokenDto.class
        );

        if (cachedEmailVerificationOpt.isPresent()) {
            long waitDuration = resetPasswordVerificationExpiringDuration - Duration.between(
                    LocalDateTime.now(), cachedEmailVerificationOpt.get().createdAt()
            ).toMinutes();
            return new ActionPerformedResponseDto(
                    false,
                    "A password reset email has been sent already. Please wait for " + waitDuration + " minute(s) to request another one."
            );
        }

        final String generatedToken = CachedVerificationTokenDto.generateRandomToken();

        try {
            emailService.sendEmail(email, "Reset your password", generatedToken);
        } catch (Exception e) {
            throw new ApiException("email_send_error", "Failed to send email due to an error: " + e.getMessage());
        }

        CachedVerificationTokenDto newCachedForgotPasswordVerificationToken = new CachedVerificationTokenDto(
                BCrypt.hashpw(generatedToken, BCrypt.gensalt()),
                LocalDateTime.now()
        );

        cacheService.putInCache(CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME, email, newCachedForgotPasswordVerificationToken);

        return new ActionPerformedResponseDto(
                true,
                "Password reset email has been sent. Please check your mailbox."
        );
    }

    public ActionPerformedResponseDto handleResetPassword(ResetPasswordRequestDto resetPasswordRequest, UserRoleEnum role) {
        Optional<UserCredentialEntity> userCredentialOpt = userCredentialRepository.findByEmail(resetPasswordRequest.email());
        if (userCredentialOpt.isEmpty()) {
            throw new BadRequestException("user_credentials_not_found", "Failed to find the profile with given email. Please consider registering.");
        }

        if (!userCredentialOpt.get().getRoles().contains(role)) {
            throw new BadRequestException(
                    "invalid_role",
                    "Unable to identify profile as a " + (role.equals(UserRoleEnum.COMPANY) ? "company" : "user") + " profile. Please consider registering."
            );
        }

        Optional<CachedVerificationTokenDto> cachedEmailVerificationOpt = cacheService.getFromCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                resetPasswordRequest.email(),
                CachedVerificationTokenDto.class
        );

        if (cachedEmailVerificationOpt.isEmpty()) {
            throw new BadRequestException("link_expired", "Password reset link is expired. Please request another one.");
        }

        CachedVerificationTokenDto cachedToken = cachedEmailVerificationOpt.get();
        if (!BCrypt.checkpw(resetPasswordRequest.token(), cachedToken.tokenHash())) {
            throw new BadRequestException("invalid_token", "Password reset link is not valid. Please request another one.");
        }

        cacheService.evictFromCache(CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME, resetPasswordRequest.email());

        UserCredentialEntity userCredential = userCredentialOpt.get();
        userCredential.setPassword(passwordEncoder.encode(resetPasswordRequest.password()));
        userCredentialRepository.save(userCredential);

        return new ActionPerformedResponseDto(
                true,
                "Password reset successfully."
        );
    }

    private <T> RegisterResponseDto handleRegistration(
            String email,
            UserRoleEnum role,
            T registerRequest,
            Class<T> cacheClass,
            BiFunction<T, UserCredentialEntity, ?> profileCreator
    ) {
        Optional<UserCredentialEntity> userCredentialOpt = userCredentialRepository.findByEmail(email);

        if (userCredentialOpt.isEmpty()) {
            final Optional<T> cachedRequest = cacheService.getFromCache(
                    CacheConfig.USER_REGISTRATION_CACHE_NAME,
                    email,
                    cacheClass
            );
            if (cachedRequest.isPresent()) {
                return new RegisterResponseDto(false, "Please verify your email first.");
            }
            // no credential entity found, save required details in cache to create it after email verification
            cacheService.putInCache(CacheConfig.USER_REGISTRATION_CACHE_NAME, email, registerRequest);
            return new RegisterResponseDto(false, "Your credentials saved successfully. Please verify your email to register your profile.");
        }
        // credential entity found, which means it's already verified, create profile entity and add role

        UserCredentialEntity userCredential = userCredentialOpt.get();
        if (userCredential.getRoles().contains(role)) {
            throw new BadRequestException("user_already_registered", "A user with given email already registered. Please try login.");
        }

        userCredential.getRoles().add(role);

        Object profileEntity = profileCreator.apply(registerRequest, userCredential);

        if (role == UserRoleEnum.COMPANY) {
            userCredential.setCompanyProfile((CompanyProfileEntity) profileEntity);
        } else {
            userCredential.setJobSeekerProfile((JobSeekerProfileEntity) profileEntity);
        }

        userCredentialRepository.save(userCredential);

        return new RegisterResponseDto(true, "Login credentials already exists. Therefore only the role was added.");
    }

    private <T, P> ActionPerformedResponseDto handleVerifyEmail(
            VerifyEmailRequestDto verifyEmailRequest,
            Class<T> cachedRegisterDetialsClass,
            UserRoleEnum role,
            BiFunction<T, UserCredentialEntity, P> profileEntityCreator
    ) {
        Optional<CachedVerificationTokenDto> cachedTokenOpt = cacheService.getFromCache(
                CacheConfig.EMAIL_VERIFICATION_CACHE_NAME,
                verifyEmailRequest.email(),
                CachedVerificationTokenDto.class
        );

        if (cachedTokenOpt.isEmpty()) {
            cacheService.evictFromCache(CacheConfig.USER_REGISTRATION_CACHE_NAME, verifyEmailRequest.email());
            throw new ResourceNotFoundException("token_expired", "Verification link is expired. Please request another one.");
        }

        CachedVerificationTokenDto cachedToken = cachedTokenOpt.get();
        if (!BCrypt.checkpw(verifyEmailRequest.token(), cachedToken.tokenHash())) {
            throw new BadRequestException("invalid_token", "Verification link is not valid. Please request another one.");
        }

        Optional<T> cachedRegistrationOpt = cacheService.getFromCache(
                CacheConfig.USER_REGISTRATION_CACHE_NAME,
                verifyEmailRequest.email(),
                cachedRegisterDetialsClass
        );

        if (cachedRegistrationOpt.isEmpty()) {
            cacheService.evictFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, verifyEmailRequest.email());
            throw new ResourceNotFoundException("user_details_not_found",
                    "We couldn’t find your registration details. This can happen if your verification was done after a long delay. Please try registering again.");
        }

        T registerDto = cachedRegistrationOpt.get();

        final String password = registerDto instanceof CompanyRegisterRequestDto ?
                ((CompanyRegisterRequestDto) registerDto).password() :
                ((JobSeekerRegisterRequestDto) registerDto).password();

        UserCredentialEntity userCredential = UserCredentialEntity.builder()
                .email(verifyEmailRequest.email())
                .password(passwordEncoder.encode(password))
                .roles(Collections.singleton(role))
                .build();

        P profile = profileEntityCreator.apply(registerDto, userCredential);

        if (role == UserRoleEnum.COMPANY) {
            userCredential.setCompanyProfile((CompanyProfileEntity) profile);
        } else {
            userCredential.setJobSeekerProfile((JobSeekerProfileEntity) profile);
        }

        userCredentialRepository.save(userCredential);

        cacheService.evictFromCache(CacheConfig.USER_REGISTRATION_CACHE_NAME, verifyEmailRequest.email());
        cacheService.evictFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, verifyEmailRequest.email());

        return new ActionPerformedResponseDto(true, "Email verified successfully.");
    }

    private LoginResponseDto handleLogin(LoginRequestDto loginRequest, UserRoleEnum role) {
        final String entityName = role.equals(UserRoleEnum.COMPANY) ? "company" : "user";

        final Optional<UserCredentialEntity> userCredential = userCredentialRepository
                .findByEmail(loginRequest.email());
        if (userCredential.isEmpty()) {
            final Optional<CachedVerificationTokenDto> cachedEmailVerificationToken = cacheService.getFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, loginRequest.email(), CachedVerificationTokenDto.class);
            if (cachedEmailVerificationToken.isPresent()) {
                throw new BadRequestException("email_not_verified", "Please verify your email before logging in.");
            }
            throw new ResourceNotFoundException("user_not_found", "Requested " + entityName + " is not registered in the system with email: " + loginRequest.email());
        }

        // check role
        if (!userCredential.get().getRoles().contains(role)) {
            throw new BadRequestException("invalid_role", "Unable to identify profile as a " + entityName + " profile. Please consider registering.");
        }

        // check password
        if (!passwordEncoder.matches(loginRequest.password(), userCredential.get().getPassword())) {
            throw new BadRequestException("invalid_credentials", "Invalid password.");
        }

        final String accessToken = jwtService.generateAccessToken(loginRequest.email(), role);
        final String refreshToken = jwtService.generateRefreshToken(loginRequest.email(), role);

        final BaseProfileDto profileDto;
        if (role.equals(UserRoleEnum.COMPANY)) {
            profileDto = profileMapper.toCompanyProfileDto(userCredential.get().getCompanyProfile());
        } else {
            profileDto = profileMapper.toJobSeekerProfileDto(userCredential.get().getJobSeekerProfile());
        }

        log.info(profileDto.toString());

        return new LoginResponseDto(accessToken, refreshToken, profileDto);
    }
}
