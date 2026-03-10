package com.database.optimization.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryMetadata {
    private String queryName;
    private long executionTimeMs;
    private long frequencyCount;
    private double resultSizeKb;
    private Instant lastAccessTimestamp;

    public void incrementFrequency() {
        this.frequencyCount++;
        this.lastAccessTimestamp = Instant.now();
    }
    
    public void updateMetrics(long newExecutionTimeMs, double newResultSizeKb) {
        // Simple rolling average or just taking the latest. For simplicity, we can just take the latest,
        // or a simple moving average. Let's do latest for now to reflect current DB performance.
        this.executionTimeMs = newExecutionTimeMs;
        this.resultSizeKb = newResultSizeKb;
        this.lastAccessTimestamp = Instant.now();
    }
}
