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
            case BASELINE       -> executeBaseline(queryName);
            case STATIC_CACHE   -> executeStaticCache(queryName);
            case ADAPTIVE_CACHE -> executeAdaptiveCache(queryName);
        };
    }

    // BASELINE — always hits DB, no caching at all
    private QueryResponse executeBaseline(String queryName) {
        long start = System.currentTimeMillis();
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - start;

        return new QueryResponse(
                queryName, ExecutionMode.BASELINE,
                execTime, false, 1, calculateSizeKb(result), result
        );
    }

    // STATIC_CACHE — fixed TTL, no ECS scoring
    private QueryResponse executeStaticCache(String queryName) {
        String cacheKey = "static_cache:" + queryName;
        long startCache = System.currentTimeMillis();
        Object cached = cacheManager.get(cacheKey);

        if (cached != null) {
            long execTime = System.currentTimeMillis() - startCache;
            return new QueryResponse(
                    queryName, ExecutionMode.STATIC_CACHE,
                    execTime, true, 0, calculateSizeKb(cached), cached
            );
        }

        long startDb = System.currentTimeMillis();
        // Note: AOP is active on dao.executeQuery() but we use a separate
        // static_cache key here so the two modes don't share cache entries
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - startDb;

        cacheManager.put(cacheKey, result, defaultStaticTtl);

        return new QueryResponse(
                queryName, ExecutionMode.STATIC_CACHE,
                execTime, false, 1, calculateSizeKb(result), result
        );
    }

    // ADAPTIVE_CACHE — ECS scoring via AOP intercepts the DAO call automatically
    // The aspect handles cache lookup and storage — this method just calls the DAO
    private QueryResponse executeAdaptiveCache(String queryName) {
        long start = System.currentTimeMillis();

        // AOP intercepts this call — cache hit/miss + ECS decision happens inside aspect
        Object result = dao.executeQuery(queryName);
        long execTime = System.currentTimeMillis() - start;

        boolean wasFromCache = decisionManager.wasLastCallCacheHit(queryName);

        return new QueryResponse(
                queryName, ExecutionMode.ADAPTIVE_CACHE,
                execTime, wasFromCache, wasFromCache ? 0 : 1,
                calculateSizeKb(result), result
        );
    }

    private double calculateSizeKb(Object obj) {
        if (obj == null) return 0.0;
        try {
            return objectMapper.writeValueAsBytes(obj).length / 1024.0;
        } catch (JsonProcessingException e) {
            log.error("Failed to calculate result size", e);
            return 0.0;
        }
    }
}