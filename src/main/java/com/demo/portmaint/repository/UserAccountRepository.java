package com.demo.portmaint.repository;

import com.demo.portmaint.model.UserAccount;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Override
    @EntityGraph(attributePaths = "role")
    List<UserAccount> findAll();

    @EntityGraph(attributePaths = "role")
    Optional<UserAccount> findByUsername(String username);
}
