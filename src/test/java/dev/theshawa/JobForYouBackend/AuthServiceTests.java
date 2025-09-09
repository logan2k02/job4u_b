package dev.theshawa.JobForYouBackend;

import dev.theshawa.JobForYouBackend.config.CacheConfig;
import dev.theshawa.JobForYouBackend.dto.CompanyRegisterRequestDto;
import dev.theshawa.JobForYouBackend.dto.LoginRequestDto;
import dev.theshawa.JobForYouBackend.dto.LoginResponseDto;
import dev.theshawa.JobForYouBackend.dto.RegisterResponseDto;
import dev.theshawa.JobForYouBackend.entity.CompanyProfileEntity;
import dev.theshawa.JobForYouBackend.entity.JobSeekerProfileEntity;
import dev.theshawa.JobForYouBackend.entity.UserCredentialEntity;
import dev.theshawa.JobForYouBackend.entity.UserRoleEnum;
import dev.theshawa.JobForYouBackend.exception.BadRequestException;
import dev.theshawa.JobForYouBackend.exception.ResourceNotFoundException;
import dev.theshawa.JobForYouBackend.repository.UserCredentialRepository;
import dev.theshawa.JobForYouBackend.service.AuthService;
import dev.theshawa.JobForYouBackend.service.CacheService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthServiceTests {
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
    void testThat_CompanyRegister_Works_WithUserCredential() {
        final String testingEmail = "mrclocktd@gmail.com";
        CompanyRegisterRequestDto req = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "123456"
        );

        RegisterResponseDto responseDto = underTest.companyRegister(req);
        Assertions.assertThat(responseDto).isNotNull();
        Assertions.assertThat(responseDto.emailVerified()).isFalse();

        Optional<CompanyRegisterRequestDto> cachedData = cacheService.getFromCache(
                CacheConfig.USER_REGISTRATION_CACHE_NAME,
                testingEmail,
                CompanyRegisterRequestDto.class
        );

        Assertions.assertThat(cachedData).isPresent();
        Assertions.assertThat(cachedData.get().email()).isEqualTo(testingEmail);
    }

    @Test
    void testThat_CompanyRegister_Fails_WithAlreadyExistingUserCredentialWithSameRole() {
        final String testingEmail = "mrclocktd@gmail.com";
        CompanyRegisterRequestDto req = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "123456"
        );

        UserCredentialEntity userCredential = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode(req.password()))
                .build();

        CompanyProfileEntity companyProfile = CompanyProfileEntity.builder()
                .name(req.name())
                .location(req.location())
                .description(req.description())
                .userCredential(userCredential)
                .build();

        userCredential.setCompanyProfile(companyProfile);

        userCredentialRepository.save(userCredential);

        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> underTest.companyRegister(req)
        );

        assertEquals("user_already_registered", ex.getErrorCode());
    }

    @Test
    void testThat_CompanyRegister_Works_WithAlreadyExistingUserCredentialWithDifferentRole() {
        final String testingEmail = "mrclocktd@gmail.com";

        UserCredentialEntity userCredential = UserCredentialEntity.builder()
                .email(testingEmail)
                .roles(Collections.singleton(UserRoleEnum.JOB_SEEKER))
                .password(passwordEncoder.encode("123456"))
                .build();

        JobSeekerProfileEntity jobSeekerProfile = JobSeekerProfileEntity.builder()
                .firstName("John")
                .lastName("Doe")
                .userCredential(userCredential)
                .build();

        userCredential.setJobSeekerProfile(jobSeekerProfile);
        userCredentialRepository.save(userCredential);

        CompanyRegisterRequestDto req = new CompanyRegisterRequestDto(
                "Test Co", "Colombo", "Test", testingEmail, "12345678"
        );

        RegisterResponseDto responseDto = underTest.companyRegister(req);
        Assertions.assertThat(responseDto).isNotNull();
        Assertions.assertThat(responseDto.emailVerified()).isTrue();
        Assertions.assertThat(responseDto.message()).isEqualTo("Login credentials already exists. Therefore only the role was added.");

        Optional<UserCredentialEntity> checkUserCredentialOpt = userCredentialRepository.findByEmail(testingEmail);
        Assertions.assertThat(checkUserCredentialOpt).isPresent();
        Assertions.assertThat(checkUserCredentialOpt.get().getRoles()).contains(UserRoleEnum.COMPANY);
        Assertions.assertThat(passwordEncoder.matches("123456", checkUserCredentialOpt.get().getPassword())).isTrue();
    }

    private void createTestCompanyProfile(String email, String password) {
        UserCredentialEntity userCredential = UserCredentialEntity.builder()
                .email(email)
                .roles(Collections.singleton(UserRoleEnum.COMPANY))
                .password(passwordEncoder.encode(password))
                .build();

        CompanyProfileEntity companyProfile = CompanyProfileEntity.builder()
                .name("ABC")
                .location("USA")
                .description("This is a test description")
                .userCredential(userCredential)
                .build();

        userCredential.setCompanyProfile(companyProfile);
        userCredentialRepository.save(userCredential);
    }

    @Test
    void testThat_CompanyLogin_Works_WithValidUserCredential() {
        final String testingEmail = "mrclocktd@gmail.com";
        final String testingPassword = "123456";

        createTestCompanyProfile(testingEmail, testingPassword);

        LoginResponseDto res = underTest.companyLogin(new LoginRequestDto(testingEmail, testingPassword));
        Assertions.assertThat(res).isNotNull();
        Assertions.assertThat(res.accessToken()).isNotNull();
        Assertions.assertThat(res.refreshToken()).isNotNull();
    }

    @Test
    void testThat_CompanyLogin_Fails_WithInValidUserCredential() {
        final String testingEmail = "mrclocktd@gmail.com";
        final String testingPassword = "123456";

        createTestCompanyProfile(testingEmail, testingPassword);

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> underTest.companyLogin(new LoginRequestDto(testingEmail + "s", testingPassword))
        );

        assertEquals("user_not_found", ex.getErrorCode());

        BadRequestException ex2 = assertThrows(
                BadRequestException.class,
                () -> underTest.companyLogin(new LoginRequestDto(testingEmail, testingPassword + "s"))
        );

        assertEquals("invalid_credentials", ex2.getErrorCode());
    }
}
