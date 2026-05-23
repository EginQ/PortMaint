package com.demo.portmaint.repository;

import com.demo.portmaint.model.PurchasePlanItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchasePlanItemRepository extends JpaRepository<PurchasePlanItem, Long> {

    List<PurchasePlanItem> findByPurchasePlanId(Long purchasePlanId);
}
