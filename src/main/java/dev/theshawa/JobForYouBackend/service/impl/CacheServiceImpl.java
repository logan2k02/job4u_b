package dev.theshawa.JobForYouBackend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.theshawa.JobForYouBackend.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CacheServiceImpl implements CacheService {
    private final CacheManager cacheManager;
    private final ObjectMapper objectMapper;

    @Override
    public void putInCache(String cacheName, String key, Object value) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.put(key, value);
        }
    }

    @Override
    public <T> Optional<T> getFromCache(String cacheName, String key, Class<T> clazz) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return Optional.empty();
        }
        Object value = cache.get(key, Object.class);
        if (value == null) {
            return Optional.empty();
        }
        T result = objectMapper.convertValue(value, clazz);
        return Optional.of(result);
    }

    @Override
    public void evictFromCache(String cacheName, String key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(key);
        }
    }

    @Override
    public void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
