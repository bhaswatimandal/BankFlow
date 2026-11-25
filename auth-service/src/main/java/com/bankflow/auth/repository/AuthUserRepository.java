package com.bankflow.auth.repository;

import com.bankflow.auth.entity.AuthUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthUserRepository extends JpaRepository<AuthUser, UUID> {

    Optional<AuthUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCustomerId(UUID customerId);   

    long countByRole(String role);
    
    Optional<AuthUser> findByCustomerId(UUID customerId);
    List<AuthUser> findAllByRole(String role);

}
