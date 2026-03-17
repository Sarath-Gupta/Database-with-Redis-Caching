package com.database.optimization.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryMetadata {

    private String queryName;
    private long executionTimeMs;
    private long frequencyCount;
    private double resultSizeKb;
    private double volatilityRate;   // NEW — normalized update rate of underlying table
    private Instant lastAccessTimestamp;

    public void incrementFrequency() {
        this.frequencyCount++;
        this.lastAccessTimestamp = Instant.now();
    }

    public void updateMetrics(long newExecutionTimeMs,
                              double newResultSizeKb,
                              double newVolatilityRate) {
        this.executionTimeMs = newExecutionTimeMs;
        this.resultSizeKb = newResultSizeKb;
        this.volatilityRate = newVolatilityRate;
        this.lastAccessTimestamp = Instant.now();
    }
}