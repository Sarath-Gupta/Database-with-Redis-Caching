package com.database.optimization.repository;

import com.database.optimization.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    // Query to find suppliers with negative balance (simple analytic)
    @Query(value = "SELECT * FROM supplier s WHERE s.acct_bal < 0 ORDER BY s.acct_bal ASC", nativeQuery = true)
    List<Supplier> findSuppliersWithNegativeBalance();
    
    // Aggregate suppliers by Nation
    @Query(value = "SELECT n.name as nation, COUNT(s.supp_key) as count, SUM(s.acct_bal) as totalBalance " +
            "FROM supplier s " +
            "JOIN nation n ON s.nation_key = n.nation_key " +
            "GROUP BY n.name", nativeQuery = true)
    List<Map<String, Object>> findSupplierStatsByNation();
}
