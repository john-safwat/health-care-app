package com.elevate.health_care.common.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

class CacheConfigTest {

    private CacheConfig cacheConfig;
    private CacheErrorHandler errorHandler;

    @BeforeEach
    void setUp() {
        cacheConfig = new CacheConfig();
        errorHandler = cacheConfig.errorHandler();
    }

    @Test
    void errorHandler_handlesGetErrorGracefullyWithoutThrowing() {
        Cache cache = mock(Cache.class);
        RuntimeException ex = new RuntimeException("Redis connection refused");

        assertDoesNotThrow(() -> errorHandler.handleCacheGetError(ex, cache, "key123"));
    }

    @Test
    void errorHandler_handlesPutErrorGracefullyWithoutThrowing() {
        Cache cache = mock(Cache.class);
        RuntimeException ex = new RuntimeException("Redis timeout");

        assertDoesNotThrow(() -> errorHandler.handleCachePutError(ex, cache, "key123", "value123"));
    }

    @Test
    void errorHandler_handlesEvictErrorGracefullyWithoutThrowing() {
        Cache cache = mock(Cache.class);
        RuntimeException ex = new RuntimeException("Redis command failed");

        assertDoesNotThrow(() -> errorHandler.handleCacheEvictError(ex, cache, "key123"));
    }

    @Test
    void errorHandler_handlesClearErrorGracefullyWithoutThrowing() {
        Cache cache = mock(Cache.class);
        RuntimeException ex = new RuntimeException("Redis flush error");

        assertDoesNotThrow(() -> errorHandler.handleCacheClearError(ex, cache));
    }
}
