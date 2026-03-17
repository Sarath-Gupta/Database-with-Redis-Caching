package com.database.optimization.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class CacheManagerService {

    private final RedisTemplate<String, Object> redisTemplate;

    // Redis SortedSet key — stores all active cache keys scored by ECS
    // This is what the paper describes in Section V-G
    private static final String ECS_SCORE_INDEX = "ecs:score:index";

    // Maximum number of entries we allow in the cache at once
    // When exceeded, lowest ECS scoring entries are evicted first
    private static final long MAX_CACHE_ENTRIES = 100L;

    /**
     * Retrieve a cached result by key.
     * Returns null on miss or error.
     */
    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.error("Cache GET failed for key: {}", key, e);
            return null;
        }
    }

    /**
     * Store a result in Redis with a TTL and register it in the ECS SortedSet.
     * If the cache is full, evict the lowest-scoring entry first.
     *
     * @param key        cache key
     * @param value      result to cache
     * @param ttlMinutes how long to keep it
     * @param ecsScore   the ECS score — used for score-based eviction ordering
     */
    public void put(String key, Object value, long ttlMinutes, double ecsScore) {
        try {
            if (value == null) return;

            // Evict lowest-scoring entries if we are at capacity
            evictIfAtCapacity();

            // Store the actual result with TTL
            redisTemplate.opsForValue().set(key, value, Duration.ofMinutes(ttlMinutes));

            // Register this key in the SortedSet scored by ECS
            // Higher ECS = higher score = protected from eviction longer
            redisTemplate.opsForZSet().add(ECS_SCORE_INDEX, key, ecsScore);

            log.debug("Cached key: {} | TTL: {} min | ECS score: {}",
                    key, ttlMinutes, String.format("%.3f", ecsScore));

        } catch (Exception e) {
            log.error("Cache PUT failed for key: {}", key, e);
        }
    }

    /**
     * Overloaded put() without ECS score — used by static cache mode.
     * Registers with score 0.0 so adaptive entries always rank above it.
     */
    public void put(String key, Object value, long ttlMinutes) {
        put(key, value, ttlMinutes, 0.0);
    }

    /**
     * Evict the lowest ECS-scoring entries when cache is at capacity.
     * This implements the score-based eviction described in paper Section V-G.
     */
    private void evictIfAtCapacity() {
        try {
            Long currentSize = redisTemplate.opsForZSet().size(ECS_SCORE_INDEX);
            if (currentSize == null || currentSize < MAX_CACHE_ENTRIES) return;

            // Get the bottom 10% of entries by ECS score
            long evictCount = Math.max(1, MAX_CACHE_ENTRIES / 10);
            Set<Object> lowestScored = redisTemplate.opsForZSet()
                    .range(ECS_SCORE_INDEX, 0, evictCount - 1);

            if (lowestScored == null || lowestScored.isEmpty()) return;

            for (Object keyObj : lowestScored) {
                String evictKey = (String) keyObj;
                redisTemplate.delete(evictKey);
                redisTemplate.opsForZSet().remove(ECS_SCORE_INDEX, evictKey);
                log.info("ECS eviction — removed low-scoring cache entry: {}", evictKey);
            }

        } catch (Exception e) {
            log.warn("Eviction check failed — skipping: {}", e.getMessage());
        }
    }

    /**
     * Remove stale keys from the SortedSet whose TTL has already expired in Redis.
     * Called periodically to keep the index clean.
     */
    public void cleanExpiredFromIndex() {
        try {
            Set<Object> allIndexed = redisTemplate.opsForZSet()
                    .range(ECS_SCORE_INDEX, 0, -1);

            if (allIndexed == null) return;

            for (Object keyObj : allIndexed) {
                String key = (String) keyObj;
                // If the actual value is gone (TTL expired) but index entry remains
                Boolean exists = redisTemplate.hasKey(key);
                if (Boolean.FALSE.equals(exists)) {
                    redisTemplate.opsForZSet().remove(ECS_SCORE_INDEX, key);
                    log.debug("Cleaned expired key from ECS index: {}", key);
                }
            }
        } catch (Exception e) {
            log.warn("Index cleanup failed: {}", e.getMessage());
        }
    }

    public void clearCache() {
        try {
            if (redisTemplate.getConnectionFactory() != null) {
                redisTemplate.getConnectionFactory()
                        .getConnection().serverCommands().flushDb();
                log.info("Redis cache fully flushed");
            }
        } catch (Exception e) {
            log.error("Cache flush failed", e);
        }
    }
}