package com.database.optimization.service;

import com.database.optimization.dto.QueryMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class DecisionManager {

    private final Map<String, QueryMetadata> metadataMap = new ConcurrentHashMap<>();

    @Value("${app.cache.threshold:100.0}")
    private double threshold;

    @Value("${app.cache.alpha:0.5}")
    private double alpha;

    @Value("${app.cache.beta:2.0}")
    private double beta;

    public void recordExecution(String queryName, long executionTimeMs, double resultSizeKb) {
        metadataMap.compute(queryName, (k, existingMeta) -> {
            if (existingMeta == null) {
                QueryMetadata newMeta = new QueryMetadata(queryName, executionTimeMs, 1, resultSizeKb, Instant.now());
                log.debug("Recorded new metadata for query {}: {}", queryName, newMeta);
                return newMeta;
            } else {
                existingMeta.incrementFrequency();
                existingMeta.updateMetrics(executionTimeMs, resultSizeKb);
                log.debug("Updated metadata for query {}: {}", queryName, existingMeta);
                return existingMeta;
            }
        });
    }

    public double computeScore(String queryName) {
        QueryMetadata meta = metadataMap.get(queryName);
        if (meta == null) {
            return 0.0;
        }

        double size = meta.getResultSizeKb() > 0 ? meta.getResultSizeKb() : 1.0;
        double score = (meta.getExecutionTimeMs() * meta.getFrequencyCount()) / size;
        
        log.info("Computed score for {}: {} (Time: {}, Freq: {}, Size: {})", 
                queryName, score, meta.getExecutionTimeMs(), meta.getFrequencyCount(), size);
        return score;
    }

    public boolean shouldCache(String queryName) {
        double score = computeScore(queryName);
        boolean decision = score > threshold;
        log.info("Decision for {}: {} (Score: {} vs Threshold: {})", queryName, decision ? "CACHE" : "DO_NOT_CACHE", score, threshold);
        return decision;
    }

    public long computeDynamicTTL(String queryName) {
        QueryMetadata meta = metadataMap.get(queryName);
        if (meta == null) {
            return 10;
        }

        long ttl = (long) (alpha * (meta.getExecutionTimeMs() / 1000.0) + beta * meta.getFrequencyCount());
        ttl = Math.max(1, Math.min(ttl, 60));
        return ttl;
    }
}
