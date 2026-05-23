package com.demo.portmaint.repository;

import com.demo.portmaint.model.Equipment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    @Override
    @EntityGraph(attributePaths = "type")
    List<Equipment> findAll();

    @EntityGraph(attributePaths = "type")
    Optional<Equipment> findWithTypeById(Long id);
}
