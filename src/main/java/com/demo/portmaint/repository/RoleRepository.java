package com.demo.portmaint.repository;

import com.demo.portmaint.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
}
