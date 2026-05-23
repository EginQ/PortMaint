package com.demo.portmaint.repository;

import com.demo.portmaint.model.PurchasePlan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchasePlanRepository extends JpaRepository<PurchasePlan, Long> {
}
