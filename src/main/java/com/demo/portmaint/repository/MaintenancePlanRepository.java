package com.demo.portmaint.repository;

import com.demo.portmaint.model.MaintenancePlan;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MaintenancePlanRepository extends JpaRepository<MaintenancePlan, Long> {

    long countByPlanStatusIgnoreCase(String planStatus);

    @EntityGraph(attributePaths = {"equipment", "creator", "reviewUser"})
    List<MaintenancePlan> findTop20ByOrderByStartTimeDesc();

    @EntityGraph(attributePaths = {"equipment", "creator", "reviewUser"})
    List<MaintenancePlan> findTop20ByPlanStatusIgnoreCaseOrderByStartTimeDesc(String planStatus);

    @Override
    @EntityGraph(attributePaths = {"equipment", "creator", "reviewUser"})
    List<MaintenancePlan> findAll();

    @Override
    @EntityGraph(attributePaths = {"equipment", "creator", "reviewUser"})
    Optional<MaintenancePlan> findById(Long id);

    @EntityGraph(attributePaths = {"equipment", "creator", "reviewUser"})
    List<MaintenancePlan> findTop20ByEquipmentIdOrderByStartTimeDesc(Long equipmentId);
}
