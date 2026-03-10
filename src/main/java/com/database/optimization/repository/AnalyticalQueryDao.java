package com.database.optimization.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class AnalyticalQueryDao {

    private final LineItemRepository lineItemRepository;
    private final SupplierRepository supplierRepository;

    public Object executeQuery(String queryName) {
        switch (queryName.toUpperCase()) {
            case "Q1":
                return lineItemRepository.findPricingSummaryReport(LocalDate.of(1998, 9, 2));
            case "Q2":
                return supplierRepository.findSupplierStatsByNation();
            case "Q3":
                return supplierRepository.findSuppliersWithNegativeBalance();
            default:
                throw new IllegalArgumentException("Unknown querying name: " + queryName);
        }
    }
}
