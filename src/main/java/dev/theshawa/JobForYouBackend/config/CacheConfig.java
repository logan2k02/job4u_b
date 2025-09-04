package dev.theshawa.JobForYouBackend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class CacheConfig {
    public static final String USER_REGISTRATION_CACHE_NAME = "userRegistrationCache";
    public static final String EMAIL_VERIFICATION_CACHE_NAME = "emailVerificationCache";
    public static final String RESET_PASSWORD_VERIFICATION_CACHE_NAME = "resetPasswordVerificationCache";

    @Value("${app.email-verification-expiring-duration}")
    private int emailVerificationExpiringDuration;

    @Value("${app.reset-password-verification-expiring-duration}")
    private int resetPasswordVerificationExpiringDuration;

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory redisConnectionFactory, ObjectMapper objectMapper) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(
                                new GenericJackson2JsonRedisSerializer(objectMapper)
                        )
                );

        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();
        cacheConfigs.put(USER_REGISTRATION_CACHE_NAME, defaultConfig.entryTtl(Duration.ofMinutes(30)));
        cacheConfigs.put(EMAIL_VERIFICATION_CACHE_NAME, defaultConfig.entryTtl(Duration.ofMinutes(emailVerificationExpiringDuration)));
        cacheConfigs.put(RESET_PASSWORD_VERIFICATION_CACHE_NAME, defaultConfig.entryTtl(Duration.ofMinutes(resetPasswordVerificationExpiringDuration)));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(defaultConfig.entryTtl(Duration.ofHours(1)))
                .withInitialCacheConfigurations(cacheConfigs)
                .build();
    }
}
