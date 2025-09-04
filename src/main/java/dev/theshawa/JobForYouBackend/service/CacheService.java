package dev.theshawa.JobForYouBackend.service;

import java.util.Optional;

public interface CacheService {
    void putInCache(String cacheName, String key, Object value);

    <T> Optional<T> getFromCache(String cacheName, String key, Class<T> clazz);

    void evictFromCache(String cacheName, String key);

    void clearCache(String cacheName);
}
