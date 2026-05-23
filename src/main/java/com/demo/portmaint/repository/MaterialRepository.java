package com.demo.portmaint.repository;

import com.demo.portmaint.model.Material;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialRepository extends JpaRepository<Material, Long> {
}
