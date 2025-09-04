package dev.theshawa.JobForYouBackend;

import dev.theshawa.JobForYouBackend.config.CacheConfig;
import dev.theshawa.JobForYouBackend.dto.CachedVerificationTokenDto;
import dev.theshawa.JobForYouBackend.dto.CompanyRegisterRequestDto;
import dev.theshawa.JobForYouBackend.service.CacheService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.Optional;

@SpringBootTest
public class CacheServiceTests {
    private final String cacheKey = "testing";

    @Autowired
    private CacheService underTest;

    @Test
    void testThatItSavesAndLoadsCache() {
        final CachedVerificationTokenDto testingObj = new CachedVerificationTokenDto(
                "123456",
                LocalDateTime.now()
        );
        underTest.evictFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, cacheKey);
        underTest.putInCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, cacheKey, testingObj);
        final Optional<CachedVerificationTokenDto> output = underTest.getFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, cacheKey, CachedVerificationTokenDto.class);
        Assertions.assertThat(output.isPresent()).isTrue();
        Assertions.assertThat(output.get()).isEqualTo(testingObj);
    }

    @Test
    void testThatItDeletesCache() {
        final CompanyRegisterRequestDto testingObj = new CompanyRegisterRequestDto(
                "Theshawa",
                "Hapugala",
                "It's okay",
                "mrclocktd@gmail.com",
                "123456"
        );

        underTest.evictFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, cacheKey);
        final Optional<CompanyRegisterRequestDto> output = underTest.getFromCache(CacheConfig.EMAIL_VERIFICATION_CACHE_NAME, cacheKey, CompanyRegisterRequestDto.class);
        Assertions.assertThat(output.isEmpty()).isTrue();
    }
}
