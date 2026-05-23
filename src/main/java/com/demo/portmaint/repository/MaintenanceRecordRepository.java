package com.demo.portmaint.repository;

import com.demo.portmaint.model.MaintenanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {

    @Override
    @EntityGraph(attributePaths = {"plan", "defect", "equipment", "maintenanceUser"})
    List<MaintenanceRecord> findAll();

    @EntityGraph(attributePaths = {"plan", "defect", "equipment", "maintenanceUser"})
    List<MaintenanceRecord> findTop10ByOrderByMaintenanceTimeDesc();

    @EntityGraph(attributePaths = {"plan", "defect", "equipment", "maintenanceUser"})
    List<MaintenanceRecord> findTop20ByEquipmentIdOrderByMaintenanceTimeDesc(Long equipmentId);
}
