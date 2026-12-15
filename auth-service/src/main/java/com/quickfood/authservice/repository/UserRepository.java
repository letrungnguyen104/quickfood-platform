package com.quickfood.authservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quickfood.authservice.entity.User;
import com.quickfood.authservice.enums.Role;

import java.util.Optional;

public interface UserRepository extends JpaRepository <User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameOrEmail(String username, String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByRole(Role role);
    Optional<User> findByEmail(String email);
}