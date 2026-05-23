package com.demo.portmaint.repository;

import com.demo.portmaint.model.Inspection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {

    @Override
    @EntityGraph(attributePaths = {"equipment", "inspector"})
    List<Inspection> findAll();

    long countByInspectionTimeBetween(LocalDateTime start, LocalDateTime end);

    long countByInspectionTimeBetweenAndResultIgnoreCase(LocalDateTime start, LocalDateTime end, String result);

    @EntityGraph(attributePaths = {"equipment", "inspector"})
    List<Inspection> findTop10ByOrderByInspectionTimeDesc();

    @EntityGraph(attributePaths = {"equipment", "inspector"})
    List<Inspection> findTop20ByEquipmentIdOrderByInspectionTimeDesc(Long equipmentId);
}
