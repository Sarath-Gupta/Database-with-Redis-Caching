package com.database.optimization.repository;

import com.database.optimization.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
interface RegionRepository extends JpaRepository<Region, Long> {}

@Repository
interface NationRepository extends JpaRepository<Nation, Long> {}

@Repository
interface CustomerRepository extends JpaRepository<Customer, Long> {}

@Repository
interface PartRepository extends JpaRepository<Part, Long> {}

@Repository
interface PartSuppRepository extends JpaRepository<PartSupp, PartSuppId> {}

@Repository
interface OrdersRepository extends JpaRepository<Orders, Long> {}
