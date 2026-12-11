package com.chargequeue.repository;

import com.chargequeue.entity.RoleName;
import com.chargequeue.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleName(RoleName roleName);
}
