package com.database.optimization.service;

import com.database.optimization.repository.LineItemRepository;
import com.database.optimization.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;


@Service
@RequiredArgsConstructor
@Slf4j
public class QueryService {

    private final LineItemRepository lineItemRepository;
    private final SupplierRepository supplierRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${app.cache.enabled:true}")
    private boolean cacheEnabled;

    @Value("${app.cache.ttl-minutes:10}")
    private long ttlMinutes;

    public List<Map<String, Object>> getPricingSummary(LocalDate shipDate) {
        String cacheKey = "query:pricing_summary:" + shipDate.toString();

        if (cacheEnabled) {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.info("Cache HIT for key: {}", cacheKey);
                return (List<Map<String, Object>>) cached;
            }
            log.info("Cache MISS for key: {}", cacheKey);
        }

        long start = System.currentTimeMillis();
        List<Map<String, Object>> rawResult = lineItemRepository.findPricingSummaryReport(shipDate);
        long duration = System.currentTimeMillis() - start;
        log.info("DB Query executed in {} ms", duration);

        List<Map<String, Object>> result = null;
        if (rawResult != null) {
            result = rawResult.stream()
                    .map(map -> (Map<String, Object>) new java.util.LinkedHashMap<>(map))
                    .collect(java.util.stream.Collectors.toList());
        }

        if (cacheEnabled && result != null && !result.isEmpty()) {
            redisTemplate.opsForValue().set(cacheKey, result, Duration.ofMinutes(ttlMinutes));
        }

        return result;
    }

    public List<Map<String, Object>> getSupplierStatsByNation() {
        String cacheKey = "query:supplier_stats:nation";

        if (cacheEnabled) {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.info("Cache HIT for key: {}", cacheKey);
                return (List<Map<String, Object>>) cached;
            }
            log.info("Cache MISS for key: {}", cacheKey);
        }

        long start = System.currentTimeMillis();
        List<Map<String, Object>> rawResult = supplierRepository.findSupplierStatsByNation();
        long duration = System.currentTimeMillis() - start;
        log.info("DB Query executed in {} ms", duration);

        List<Map<String, Object>> result = null;
        if (rawResult != null) {
            result = rawResult.stream()
                    .map(map -> (Map<String, Object>) new java.util.LinkedHashMap<>(map))
                    .collect(java.util.stream.Collectors.toList());
        }

        if (cacheEnabled && result != null && !result.isEmpty()) {
            redisTemplate.opsForValue().set(cacheKey, result, Duration.ofMinutes(ttlMinutes));
        }

        return result;
    }

    public void clearCache() {
        if (redisTemplate.getConnectionFactory() != null) {
            redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
            log.info("Redis Cache Flushed");
        }
    }

    public void setCacheEnabled(boolean enabled) {
        this.cacheEnabled = enabled;
        log.info("Cache Enabled set to: {}", enabled);
    }
}
