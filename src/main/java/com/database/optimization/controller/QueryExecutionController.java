package com.database.optimization.controller;

import com.database.optimization.dto.ExecutionMode;
import com.database.optimization.dto.QueryResponse;
import com.database.optimization.service.AdaptiveQueryOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/query")
@RequiredArgsConstructor
public class QueryExecutionController {

    private final AdaptiveQueryOrchestrator orchestrator;

    /**
     * Executes queries based on mode.
     * @param q Query name (e.g., Q1, Q2, Q3)
     * @param mode Execution mode (BASELINE, STATIC_CACHE, ADAPTIVE_CACHE)
     * @return Execution metrics and optionally data.
     */
    @GetMapping
    public ResponseEntity<QueryResponse> executeQuery(
            @RequestParam("q") String q,
            @RequestParam("mode") ExecutionMode mode) {
        
        QueryResponse response = orchestrator.execute(q, mode);
        return ResponseEntity.ok(response);
    }
}
