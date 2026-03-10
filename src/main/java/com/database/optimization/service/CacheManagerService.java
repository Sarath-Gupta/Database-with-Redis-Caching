package com.database.optimization.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class CacheManagerService {

    private final RedisTemplate<String, Object> redisTemplate;

    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("Failed to retrieve from cache for key: {}", key, e);
            return null;
        }
    }

    public void put(String key, Object value, long ttlMinutes) {
        try {
            if (value != null) {
                redisTemplate.opsForValue().set(key, value, Duration.ofMinutes(ttlMinutes));
                log.debug("Stored in cache key: {} with TTL: {} min", key, ttlMinutes);
            }
        } catch (Exception e) {
            log.error("Failed to store in cache for key: {}", key, e);
        }
    }

    public void clearCache() {
        try {
            if (redisTemplate.getConnectionFactory() != null) {
                redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
                log.info("Redis cache completely flushed via CacheManagerService");
            }
        } catch (Exception e) {
            log.error("Failed to flush cache", e);
        }
    }
}
