package com.database.optimization.service;

import com.database.optimization.repository.LineItemRepository;
import com.database.optimization.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueryService {

    private final LineItemRepository lineItemRepository;
    private final SupplierRepository supplierRepository;

    public List<Map<String, Object>> getPricingSummary(LocalDate shipDate) {
        log.info("Executing DB query: getPricingSummary for date {}", shipDate);
        List<Map<String, Object>> rawResult =
                lineItemRepository.findPricingSummaryReport(shipDate);

        if (rawResult == null) return List.of();

        return rawResult.stream()
                .map(map -> (Map<String, Object>) new java.util.LinkedHashMap<>(map))
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getSupplierStatsByNation() {
        log.info("Executing DB query: getSupplierStatsByNation");
        List<Map<String, Object>> rawResult =
                supplierRepository.findSupplierStatsByNation();

        if (rawResult == null) return List.of();

        return rawResult.stream()
                .map(map -> (Map<String, Object>) new java.util.LinkedHashMap<>(map))
                .collect(Collectors.toList());
    }
}