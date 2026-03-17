package com.database.optimization.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class VolatilityTrackerService {

    private final JdbcTemplate jdbcTemplate;

    private final CacheManagerService cacheManagerService;

    // Stores latest update counts per table name
    private final Map<String, Long> updateCountMap = new ConcurrentHashMap<>();

    // Stores the previous snapshot — used to compute delta per polling interval
    private final Map<String, Long> previousCountMap = new ConcurrentHashMap<>();

    // Stores computed delta (updates since last poll) per table
    private final Map<String, Long> deltaMap = new ConcurrentHashMap<>();

    // Tables we care about — matches your TPC-H schema
    private static final java.util.List<String> TRACKED_TABLES = java.util.List.of(
            "lineitem", "supplier", "orders", "customer",
            "part", "partsupp", "nation", "region"
    );

    public VolatilityTrackerService(JdbcTemplate jdbcTemplate, CacheManagerService cacheManagerService) {
        this.jdbcTemplate = jdbcTemplate;
        this.cacheManagerService = cacheManagerService;
    }

    // Runs every 30 seconds — polls performance_schema for update counts
    @Scheduled(fixedDelay = 30000)
    public void pollUpdateCounts() {
        String sql = """
        SELECT OBJECT_NAME as table_name, COUNT_WRITE as rows_changed
        FROM performance_schema.table_io_waits_summary_by_table
        WHERE OBJECT_SCHEMA = DATABASE()
        AND OBJECT_NAME IN (%s)
        """.formatted(buildInClause());

        try {
            jdbcTemplate.queryForList(sql).forEach(row -> {
                String table = ((String) row.get("table_name")).toLowerCase();
                long current = toLong(row.get("rows_changed"));

                long previous = previousCountMap.getOrDefault(table, current);
                long delta = Math.max(0, current - previous);

                deltaMap.put(table, delta);
                previousCountMap.put(table, current);
                updateCountMap.put(table, current);

                if (delta > 0) {
                    log.debug("Volatility poll — table: {}, delta updates: {}", table, delta);
                }
            });
        } catch (Exception e) {
            log.warn("Failed to poll performance_schema — volatility will default to 0. " +
                    "Reason: {}", e.getMessage());
        }
    }

    /**
     * Returns a normalized volatility score (0.0 to 1.0) for the given table.
     * Score is relative to the most volatile table seen in the current window.
     */
    public double getVolatilityScore(String tableName) {
        if (deltaMap.isEmpty()) return 0.0;

        long tableUpdates = deltaMap.getOrDefault(tableName.toLowerCase(), 0L);
        long maxUpdates = deltaMap.values().stream()
                .mapToLong(Long::longValue)
                .max()
                .orElse(1L);

        if (maxUpdates == 0) return 0.0;

        return (double) tableUpdates / maxUpdates;
    }

    /**
     * Returns the highest volatility score across all tables involved in a query.
     * We use the max because a query is only as stable as its most volatile table.
     */
    public double getQueryVolatility(String queryName) {
        return switch (queryName.toUpperCase()) {
            case "Q1" -> getVolatilityScore("lineitem");
            case "Q2" -> Math.max(
                    getVolatilityScore("supplier"),
                    getVolatilityScore("nation")
            );
            case "Q3" -> getVolatilityScore("supplier");
            default   -> 0.0;
        };
    }

    private String buildInClause() {
        return TRACKED_TABLES.stream()
                .map(t -> "'" + t + "'")
                .reduce((a, b) -> a + "," + b)
                .orElse("''");
    }

    private long toLong(Object val) {
        if (val == null) return 0L;
        if (val instanceof Number n) return n.longValue();
        try { return Long.parseLong(val.toString()); }
        catch (NumberFormatException e) { return 0L; }
    }

    @Scheduled(fixedDelay = 300000)
    public void cleanCacheIndex() {
        cacheManagerService.cleanExpiredFromIndex();
        log.debug("ECS SortedSet index cleanup complete");
    }
}