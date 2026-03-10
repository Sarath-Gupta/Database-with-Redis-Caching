package com.database.optimization.service;

import com.database.optimization.dto.ExecutionMode;
import com.database.optimization.dto.QueryResponse;
import com.database.optimization.repository.AnalyticalQueryDao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdaptiveQueryOrchestrator {

    private final AnalyticalQueryDao dao;
    private final CacheManagerService cacheManager;
    private final DecisionManager decisionManager;
    private final ObjectMapper objectMapper;

    @Value("${app.cache.ttl-minutes:10}")
    private long defaultStaticTtl;

    public QueryResponse execute(String queryName, ExecutionMode mode) {
        log.info("Executing query {} in mode {}", queryName, mode);

        return switch (mode) {
            case BASELINE -> executeBaseline(queryName);
            case STATIC_CACHE -> executeStaticCache(queryName);
            case ADAPTIVE_CACHE -> executeAdaptiveCache(queryName);
        };
    }

    private QueryResponse executeBaseline(String queryName) {
        long start = System.currentTimeMillis();
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - start;

        double sizeKb = calculateSizeKb(result);

        return new QueryResponse(
                queryName, ExecutionMode.BASELINE, execTime, false, 1, sizeKb, result
        );
    }

    private QueryResponse executeStaticCache(String queryName) {
        String cacheKey = "static_cache:" + queryName;
        long startCache = System.currentTimeMillis();
        Object cached = cacheManager.get(cacheKey);
        
        if (cached != null) {
            long execTime = System.currentTimeMillis() - startCache;
            return new QueryResponse(
                    queryName, ExecutionMode.STATIC_CACHE, execTime, true, 0, calculateSizeKb(cached), cached
            );
        }

        long startDb = System.currentTimeMillis();
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - startDb;
        double sizeKb = calculateSizeKb(result);

        cacheManager.put(cacheKey, result, defaultStaticTtl);

        return new QueryResponse(
                queryName, ExecutionMode.STATIC_CACHE, execTime, false, 1, sizeKb, result
        );
    }

    private QueryResponse executeAdaptiveCache(String queryName) {
        String cacheKey = "adaptive_cache:" + queryName;
        long startCache = System.currentTimeMillis();
        Object cached = cacheManager.get(cacheKey);

        if (cached != null) {
            long execTime = System.currentTimeMillis() - startCache;
            decisionManager.recordExecution(queryName, execTime, calculateSizeKb(cached));
            return new QueryResponse(
                    queryName, ExecutionMode.ADAPTIVE_CACHE, execTime, true, 0, calculateSizeKb(cached), cached
            );
        }

        long startDb = System.currentTimeMillis();
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - startDb;
        double sizeKb = calculateSizeKb(result);

        decisionManager.recordExecution(queryName, execTime, sizeKb);

        if (decisionManager.shouldCache(queryName)) {
            long dynamicTtl = decisionManager.computeDynamicTTL(queryName);
            cacheManager.put(cacheKey, result, dynamicTtl);
            log.info("Adaptive Cache decision: CACHED for {} min", dynamicTtl);
        } else {
            log.info("Adaptive Cache decision: DID NOT CACHE");
        }

        return new QueryResponse(
                queryName, ExecutionMode.ADAPTIVE_CACHE, execTime, false, 1, sizeKb, result
        );
    }

    private double calculateSizeKb(Object obj) {
        if (obj == null) return 0.0;
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(obj);
            return bytes.length / 1024.0;
        } catch (JsonProcessingException e) {
            log.error("Failed to calculate size for object", e);
            return 0.0;
        }
    }
}
