package dev.theshawa.JobForYouBackend;

import dev.theshawa.JobForYouBackend.config.CacheConfig;
import dev.theshawa.JobForYouBackend.dto.*;
import dev.theshawa.JobForYouBackend.entity.CompanyProfileEntity;
import dev.theshawa.JobForYouBackend.entity.JobSeekerProfileEntity;
import dev.theshawa.JobForYouBackend.entity.UserCredentialEntity;
import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;
import dev.theshawa.JobForYouBackend.exception.BadRequestException;
import dev.theshawa.JobForYouBackend.exception.ResourceNotFoundException;
import dev.theshawa.JobForYouBackend.repository.UserCredentialRepository;
import dev.theshawa.JobForYouBackend.service.AuthService;
import dev.theshawa.JobForYouBackend.service.CacheService;
import dev.theshawa.JobForYouBackend.service.EmailService;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.eq;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
public class AuthServiceTests {
    private final String testingEmail = "mrclocktd@gmail.com";

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private AuthService underTest;

    @Autowired
    private CacheService cacheService;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setup() {
        cacheService.clearCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME);
        cacheService.clearCache(CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME);
        cacheService.clearCache(CacheConfig.USER_REGISTRATION_CACHE_NAME);
        userCredentialRepository.deleteAll();
    }

    @Test
    void testThat_CompanyRegister_Works() {
        // --- Scenario 1: Fresh registration ---
        CompanyRegisterRequestDto req1 = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "123456"
        );

        RegisterResponseDto responseDto1 = underTest.companyRegister(req1);
        assertNotNull(responseDto1);
        assertFalse(responseDto1.emailVerified());

        Optional<CompanyRegisterRequestDto> cachedData = cacheService.getFromCache(
                CacheConfig.USER_REGISTRATION_CACHE_NAME,
                testingEmail,
                CompanyRegisterRequestDto.class
        );
        assertTrue(cachedData.isPresent());
        assertEquals(testingEmail, cachedData.get().email());

        // cleanup for next scenario
        cacheService.clearCache(CacheConfig.USER_REGISTRATION_CACHE_NAME);
        userCredentialRepository.deleteAll();

        // --- Scenario 2: Already existing user with SAME role ---
        CompanyRegisterRequestDto req2 = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "123456"
        );

        UserCredentialEntity existingCompanyUser = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode(req2.password()))
                .build();

        CompanyProfileEntity companyProfile = CompanyProfileEntity.builder()
                .name(req2.name())
                .location(req2.location())
                .description(req2.description())
                .userCredential(existingCompanyUser)
                .build();

        existingCompanyUser.setCompanyProfile(companyProfile);
        userCredentialRepository.save(existingCompanyUser);

        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> underTest.companyRegister(req2)
        );
        assertEquals("user_already_registered", ex.getErrorCode());

        // cleanup for next scenario
        userCredentialRepository.deleteAll();

        // --- Scenario 3: Already existing user with DIFFERENT role ---
        UserCredentialEntity existingJobSeeker = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.JOB_SEEKER))
                .password(passwordEncoder.encode("123456"))
                .build();

        JobSeekerProfileEntity jobSeekerProfile = JobSeekerProfileEntity.builder()
                .firstName("John")
                .lastName("Doe")
                .userCredential(existingJobSeeker)
                .build();

        existingJobSeeker.setJobSeekerProfile(jobSeekerProfile);
        userCredentialRepository.save(existingJobSeeker);

        CompanyRegisterRequestDto req3 = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "12345678"
        );

        RegisterResponseDto responseDto3 = underTest.companyRegister(req3);
        assertNotNull(responseDto3);
        assertTrue(responseDto3.emailVerified());
        assertEquals("Login credentials already exists. Therefore only the role was added.", responseDto3.message());

        Optional<UserCredentialEntity> updatedUserOpt = userCredentialRepository.findByEmail(testingEmail);
        assertTrue(updatedUserOpt.isPresent());
        assertTrue(updatedUserOpt.get().getRoles().contains(UserRoleEnum.COMPANY));
        assertTrue(passwordEncoder.matches("123456", updatedUserOpt.get().getPassword()));
    }

    @Test
    void testThat_CompanyLogin_Works() {
        final String testingPassword = "123456";

        // --- Setup: create valid company profile ---
        UserCredentialEntity userCredential = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode(testingPassword))
                .build();

        CompanyProfileEntity companyProfile = CompanyProfileEntity.builder()
                .name("ABC")
                .location("USA")
                .description("This is a test description")
                .userCredential(userCredential)
                .build();

        userCredential.setCompanyProfile(companyProfile);
        userCredentialRepository.save(userCredential);

        // --- Scenario 1: Valid login ---
        LoginResponseDto validRes = underTest.companyLogin(new LoginRequestDto(testingEmail, testingPassword));
        assertNotNull(validRes);
        assertNotNull(validRes.accessToken());
        assertNotNull(validRes.refreshToken());

        // --- Scenario 2: Invalid email ---
        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> underTest.companyLogin(new LoginRequestDto(testingEmail + "s", testingPassword))
        );
        assertEquals("user_not_found", ex.getErrorCode());

        // --- Scenario 3: Invalid password ---
        BadRequestException ex2 = assertThrows(
                BadRequestException.class,
                () -> underTest.companyLogin(new LoginRequestDto(testingEmail, testingPassword + "s"))
        );
        assertEquals("invalid_credentials", ex2.getErrorCode());
    }

    @Test
    void testThat_CompanySendVerificationEmail_Works() throws MessagingException {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);

        doNothing().when(emailService).sendEmail(
                eq(testingEmail),
                eq("Verify your Email"),
                captor.capture()
        );

        underTest.sendVerificationEmail(testingEmail);

        String plainToken = captor.getValue();

        Optional<CachedVerificationTokenDto> cachedOpt = cacheService.getFromCache(
                CacheConfig.EMAIL_VERIFICATION_CACHE_NAME,
                testingEmail,
                CachedVerificationTokenDto.class
        );

        assertTrue(cachedOpt.isPresent());
        assertTrue(BCrypt.checkpw(plainToken, cachedOpt.get().tokenHash()));
    }

    @Test
    void testThat_CompanyVerifyEmail_Works() throws MessagingException {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);

        doNothing().when(emailService).sendEmail(
                eq(testingEmail),
                eq("Verify your Email"),
                captor.capture()
        );

        underTest.sendVerificationEmail(testingEmail);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                underTest.companyVerifyEmail(new VerifyEmailRequestDto(testingEmail, ""))
        );

        assertEquals("invalid_token", ex.getErrorCode());

        underTest.companyRegister(
                new CompanyRegisterRequestDto(
                        "Abc",
                        "New York",
                        "bla bla",
                        testingEmail,
                        "123456"
                )
        );

        underTest.sendVerificationEmail(testingEmail);

        String plainToken = captor.getValue();

        ActionPerformedResponseDto res = underTest.companyVerifyEmail(new VerifyEmailRequestDto(testingEmail, plainToken));
        assertNotNull(res);
        assertTrue(res.success());

        Optional<CachedVerificationTokenDto> cachedOpt = cacheService.getFromCache(
                CacheConfig.EMAIL_VERIFICATION_CACHE_NAME,
                testingEmail,
                CachedVerificationTokenDto.class
        );

        assertTrue(cachedOpt.isEmpty());

        Optional<CompanyRegisterRequestDto> registerOpt = cacheService.getFromCache(
                CacheConfig.USER_REGISTRATION_CACHE_NAME,
                testingEmail,
                CompanyRegisterRequestDto.class
        );

        assertTrue(registerOpt.isEmpty());
    }

    @Test
    void testThat_CompanyResetPasswordRequest_Works() throws MessagingException {
        // must throw error when no userCredential entity found on db
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> underTest.companyResetPasswordRequest(testingEmail)
        );

        assertEquals("user_credentials_not_found", ex.getErrorCode());

        // must throw error on mismatching role
        UserCredentialEntity user = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.JOB_SEEKER)) // wrong role
                .password(passwordEncoder.encode("123456"))
                .build();

        userCredentialRepository.save(user);

        BadRequestException ex2 = assertThrows(
                BadRequestException.class,
                () -> underTest.companyResetPasswordRequest(testingEmail)
        );

        assertEquals("invalid_role", ex2.getErrorCode());

        userCredentialRepository.delete(user);

        // must send failed response with email already sent message
        UserCredentialEntity user2 = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode("123456"))
                .build();

        userCredentialRepository.save(user2);

        CachedVerificationTokenDto cachedToken = new CachedVerificationTokenDto(
                "hashedToken",
                LocalDateTime.now()
        );

        cacheService.putInCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                testingEmail,
                cachedToken
        );

        ActionPerformedResponseDto res = underTest.companyResetPasswordRequest(testingEmail);

        assertFalse(res.success());
        assertTrue(res.message().contains("password reset email has been sent already"));

        cacheService.clearCache(CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME);
        userCredentialRepository.delete(user2);

        // must return success response
        UserCredentialEntity user3 = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode("123456"))
                .build();

        userCredentialRepository.save(user3);

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);

        doNothing().when(emailService).sendEmail(
                eq(testingEmail),
                eq("Reset your password"),
                tokenCaptor.capture()
        );

        ActionPerformedResponseDto res2 = underTest.companyResetPasswordRequest(testingEmail);

        assertNotNull(res2);
        assertTrue(res2.success());
        assertTrue(res2.message().contains("Password reset email has been sent"));

        Optional<CachedVerificationTokenDto> cachedOpt = cacheService.getFromCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                testingEmail,
                CachedVerificationTokenDto.class
        );

        String plainToken = tokenCaptor.getValue();

        assertTrue(cachedOpt.isPresent());
        assertTrue(BCrypt.checkpw(plainToken, cachedOpt.get().tokenHash()));
    }

    @Test
    void testThat_CompanyResetPassword_Works() {
        // prepare test user in DB
        UserCredentialEntity user = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode("oldPassword123"))
                .build();

        userCredentialRepository.save(user);

        // create a plain token and hash it (simulating what happens in request phase)
        String plainToken = UUID.randomUUID().toString();
        String hashedToken = BCrypt.hashpw(plainToken, BCrypt.gensalt());

        // put token in cache
        CachedVerificationTokenDto cachedToken = new CachedVerificationTokenDto(
                hashedToken,
                LocalDateTime.now()
        );

        cacheService.putInCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                testingEmail,
                cachedToken
        );

        // now prepare DTO with plainToken and a new password
        ResetPasswordRequestDto dto = new ResetPasswordRequestDto(
                testingEmail,
                "newPassword123",
                plainToken
        );

        // run service
        ActionPerformedResponseDto res = underTest.companyResetPassword(dto);

        // assertions
        assertNotNull(res);
        assertTrue(res.success());
        assertTrue(res.message().contains("Password reset successful"));

        // fetch updated user
        Optional<UserCredentialEntity> updatedUserOpt = userCredentialRepository.findByEmail(testingEmail);
        assertTrue(updatedUserOpt.isPresent());

        UserCredentialEntity updatedUser = updatedUserOpt.get();

        // password should be updated (encoded)
        assertTrue(passwordEncoder.matches("newPassword123", updatedUser.getPassword()));

        // cache should be cleared after successful reset
        Optional<CachedVerificationTokenDto> cacheAfter = cacheService.getFromCache(
                CacheConfig.RESET_PASSWORD_VERIFICATION_CACHE_NAME,
                testingEmail,
                CachedVerificationTokenDto.class
        );
        assertTrue(cacheAfter.isEmpty());

        // cleanup
        userCredentialRepository.delete(updatedUser);
    }
}
