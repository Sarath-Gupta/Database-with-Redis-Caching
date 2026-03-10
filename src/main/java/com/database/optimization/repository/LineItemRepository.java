package com.database.optimization.repository;

import com.database.optimization.entity.LineItem;
import com.database.optimization.entity.LineItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public interface LineItemRepository extends JpaRepository<LineItem, LineItemId> {

    // TPC-H Query 1: Pricing Summary Report Query (Simplified)
    // Aggregates data for a given date range
    @Query(value = """
            SELECT 
                l.return_flag as returnFlag, 
                l.line_status as lineStatus, 
                SUM(l.quantity) as sumQty, 
                SUM(l.extended_price) as sumBasePrice, 
                SUM(l.extended_price * (1 - l.discount)) as sumDiscPrice, 
                SUM(l.extended_price * (1 - l.discount) * (1 + l.tax)) as sumCharge, 
                AVG(l.quantity) as avgQty, 
                AVG(l.extended_price) as avgPrice, 
                AVG(l.discount) as avgDisc, 
                COUNT(*) as countOrder 
            FROM 
                lineitem l 
            WHERE 
                l.ship_date <= :shipDate 
            GROUP BY 
                l.return_flag, 
                l.line_status 
            ORDER BY 
                l.return_flag, 
                l.line_status
            """, nativeQuery = true)
    List<Map<String, Object>> findPricingSummaryReport(LocalDate shipDate);
}
