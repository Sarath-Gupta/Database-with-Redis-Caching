package com.database.optimization.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryResponse {
    private String query;
    private ExecutionMode mode;
    private long executionTimeMs;
    private boolean cacheHit;
    private int dbCalls;
    private double resultSizeKb;
    
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Object data; // Optional the actual data
}
