package com.database.optimization.service;

import com.database.optimization.dto.QueryMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class DecisionManager {

    private final Map<String, Boolean> lastCacheHitMap = new ConcurrentHashMap<>();
    // Stores per-query runtime metadata
    private final Map<String, QueryMetadata> metadataMap = new ConcurrentHashMap<>();

    // Tracks the max values seen so far — used for normalization
    private volatile long maxExecutionTimeMs = 1L;
    private volatile long maxFrequencyCount = 1L;
    private volatile double maxResultSizeKb = 1.0;
    private volatile double maxVolatilityRate = 1.0;

    // ECS decision band thresholds (from paper Table I)
    private static final double HIGH_BENEFIT_THRESHOLD = 0.70;
    private static final double MODERATE_BENEFIT_THRESHOLD = 0.40;

    // TTL values in minutes per band
    private static final long HIGH_BENEFIT_TTL = 60L;
    private static final long MODERATE_BENEFIT_TTL = 20L;

    // ECS component weights (from paper Section VII-F)
    private static final double W_COST = 0.4;
    private static final double W_FREQ = 0.3;
    private static final double W_VOLATILITY = 0.2;
    private static final double W_MEMORY = 0.1;

    public void recordExecution(String queryName, long executionTimeMs,
                                double resultSizeKb, double volatilityRate) {
        // Update global max trackers for normalization
        if (executionTimeMs > maxExecutionTimeMs) maxExecutionTimeMs = executionTimeMs;
        if (resultSizeKb > maxResultSizeKb) maxResultSizeKb = resultSizeKb;
        if (volatilityRate > maxVolatilityRate) maxVolatilityRate = volatilityRate;

        metadataMap.compute(queryName, (k, existing) -> {
            if (existing == null) {
                QueryMetadata meta = new QueryMetadata(
                        queryName, executionTimeMs, 1L,
                        resultSizeKb, volatilityRate, Instant.now());
                log.debug("New metadata for {}: {}", queryName, meta);
                return meta;
            } else {
                existing.incrementFrequency();
                existing.updateMetrics(executionTimeMs, resultSizeKb, volatilityRate);
                log.debug("Updated metadata for {}: {}", queryName, existing);
                return existing;
            }
        });

        // Update max frequency after incrementing
        long freq = metadataMap.get(queryName).getFrequencyCount();
        if (freq > maxFrequencyCount) maxFrequencyCount = freq;
    }

    public double computeECS(String queryName) {
        QueryMetadata meta = metadataMap.get(queryName);
        if (meta == null) return 0.0;

        // Normalize each component to 0–1 range (paper Section VII-A to VII-E)
        double C = (double) meta.getExecutionTimeMs() / maxExecutionTimeMs;
        double F = (double) meta.getFrequencyCount() / maxFrequencyCount;
        double V = meta.getVolatilityRate() / maxVolatilityRate;
        double M = meta.getResultSizeKb() / maxResultSizeKb;

        // Weighted ECS formula (paper Section VII-F)
        // ECS = 0.4C + 0.3F + 0.2(1-V) + 0.1(1-M)
        double ecs = W_COST * C
                + W_FREQ * F
                + W_VOLATILITY * (1 - V)
                + W_MEMORY * (1 - M);

        // Apply volatility discount factor: ECS_final = ECS × (1 - 0.5V)
        // This ensures high-volatility queries are penalized even if they
        // score well on cost and frequency (paper Section VII-F)
        double ecsFinal = ecs * (1 - 0.5 * V);

        log.info("ECS for {} — C:{} F:{} V:{} M:{} → ECS:{} → ECS_final:{}",
                queryName,
                String.format("%.3f", C),
                String.format("%.3f", F),
                String.format("%.3f", V),
                String.format("%.3f", M),
                String.format("%.3f", ecs),
                String.format("%.3f", ecsFinal));

        return ecsFinal;
    }

    public boolean shouldCache(String queryName) {
        double ecs = computeECS(queryName);
        boolean decision = ecs >= MODERATE_BENEFIT_THRESHOLD;
        log.info("Cache decision for {} — ECS:{} → {}",
                queryName,
                String.format("%.3f", ecs),
                decision ? "CACHE" : "DO_NOT_CACHE");
        return decision;
    }

    // TTL assignment from paper Table I — three decision bands
    public long computeDynamicTTL(String queryName) {
        double ecs = computeECS(queryName);

        if (ecs >= HIGH_BENEFIT_THRESHOLD) {
            log.info("TTL band for {}: HIGH_BENEFIT → {} min", queryName, HIGH_BENEFIT_TTL);
            return HIGH_BENEFIT_TTL;
        } else if (ecs >= MODERATE_BENEFIT_THRESHOLD) {
            // Scale TTL linearly within the moderate band (0.40–0.69)
            double bandPosition = (ecs - MODERATE_BENEFIT_THRESHOLD)
                    / (HIGH_BENEFIT_THRESHOLD - MODERATE_BENEFIT_THRESHOLD);
            long ttl = (long) (5 + bandPosition * (MODERATE_BENEFIT_TTL - 5));
            log.info("TTL band for {}: MODERATE_BENEFIT → {} min", queryName, ttl);
            return ttl;
        } else {
            // Should not reach here since shouldCache() returns false below threshold
            return 1L;
        }
    }

    public void recordCacheHit(String queryName, boolean wasHit) {
        lastCacheHitMap.put(queryName.toUpperCase(), wasHit);
    }

    public boolean wasLastCallCacheHit(String queryName) {
        return lastCacheHitMap.getOrDefault(queryName.toUpperCase(), false);
    }
}