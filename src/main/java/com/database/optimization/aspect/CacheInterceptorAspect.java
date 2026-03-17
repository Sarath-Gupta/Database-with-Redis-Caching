package com.database.optimization.aspect;

import com.database.optimization.service.CacheManagerService;
import com.database.optimization.service.DecisionManager;
import com.database.optimization.service.VolatilityTrackerService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class CacheInterceptorAspect {

    private final CacheManagerService cacheManager;
    private final DecisionManager decisionManager;
    private final VolatilityTrackerService volatilityTracker;
    private final ObjectMapper objectMapper;

    @Pointcut("execution(* com.database.optimization.repository" +
            ".AnalyticalQueryDao.executeQuery(..))")
    public void analyticalQueryExecution() {}

    @Around("analyticalQueryExecution()")
    public Object interceptQuery(ProceedingJoinPoint joinPoint) throws Throwable {

        String queryName = (String) joinPoint.getArgs()[0];
        String cacheKey = "aop_cache:" + queryName.toUpperCase();

        // --- CACHE HIT path ---
        Object cached = cacheManager.get(cacheKey);
        if (cached != null) {
            long startHit = System.currentTimeMillis();
            long hitTime = System.currentTimeMillis() - startHit;

            double sizeKb = calculateSizeKb(cached);
            double volatility = volatilityTracker.getQueryVolatility(queryName);

            decisionManager.recordExecution(queryName, hitTime, sizeKb, volatility);
            decisionManager.recordCacheHit(queryName, true); // ← ADDED HERE

            log.info("AOP Cache HIT for query: {} ({}kb)", queryName,
                    String.format("%.2f", sizeKb));
            return cached;
        }

        // --- CACHE MISS path ---
        log.info("AOP Cache MISS for query: {} — proceeding to DB", queryName);

        long startDb = System.currentTimeMillis();
        Object result = joinPoint.proceed();
        long execTime = System.currentTimeMillis() - startDb;

        double sizeKb = calculateSizeKb(result);
        double volatility = volatilityTracker.getQueryVolatility(queryName);

        decisionManager.recordExecution(queryName, execTime, sizeKb, volatility);
        decisionManager.recordCacheHit(queryName, false); // ← ADDED HERE

        if (decisionManager.shouldCache(queryName)) {
            long ttl = decisionManager.computeDynamicTTL(queryName);
            cacheManager.put(cacheKey, result, ttl, decisionManager.computeECS(queryName));
            log.info("AOP decision: CACHED query {} for {} min (ECS: {})",
                    queryName, ttl,
                    String.format("%.3f", decisionManager.computeECS(queryName)));
        } else {
            log.info("AOP decision: NOT CACHED query {} (ECS: {} below threshold)",
                    queryName,
                    String.format("%.3f", decisionManager.computeECS(queryName)));
        }

        return result;
    }

    private double calculateSizeKb(Object obj) {
        if (obj == null) return 0.0;
        try {
            return objectMapper.writeValueAsBytes(obj).length / 1024.0;
        } catch (Exception e) {
            log.warn("Could not calculate result size for caching decision", e);
            return 0.0;
        }
    }
}