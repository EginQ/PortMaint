package com.demo.portmaint.repository;

import com.demo.portmaint.model.MaterialUsage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialUsageRepository extends JpaRepository<MaterialUsage, Long> {

    @Override
    @EntityGraph(attributePaths = {"record", "equipment", "material"})
    List<MaterialUsage> findAll();
}
