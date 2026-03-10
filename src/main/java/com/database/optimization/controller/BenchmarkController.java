package com.database.optimization.controller;

import com.database.optimization.service.QueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/benchmark")
@RequiredArgsConstructor
public class BenchmarkController {

    private final QueryService queryService;

    @GetMapping("/pricing-summary")
    public ResponseEntity<Map<String, Object>> getPricingSummary(
            @RequestParam(value = "date", defaultValue = "1998-12-01") 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        
        long start = System.currentTimeMillis();
        List<Map<String, Object>> data = queryService.getPricingSummary(date);
        long duration = System.currentTimeMillis() - start;

        Map<String, Object> response = new HashMap<>();
        response.put("executionTimeMs", duration);
        response.put("resultCount", data.size());
        response.put("data", data);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/supplier-stats")
    public ResponseEntity<Map<String, Object>> getSupplierStats() {
        long start = System.currentTimeMillis();
        List<Map<String, Object>> data = queryService.getSupplierStatsByNation();
        long duration = System.currentTimeMillis() - start;

        Map<String, Object> response = new HashMap<>();
        response.put("executionTimeMs", duration);
        response.put("resultCount", data.size());
        response.put("data", data);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/config/cache")
    public ResponseEntity<String> toggleCache(@RequestParam boolean enabled) {
        queryService.setCacheEnabled(enabled);
        return ResponseEntity.ok("Cache enabled: " + enabled);
    }

    @PostMapping("/config/flush")
    public ResponseEntity<String> flushCache() {
        queryService.clearCache();
        return ResponseEntity.ok("Cache flushed");
    }
}
