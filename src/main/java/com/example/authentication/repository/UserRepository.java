package com.example.authentication.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.authentication.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    // Custom query methods can be defined here if needed
    User findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByBvn(String bvn);
    boolean existsByNin(String nin);
    List<User> findByAuthorizeTier(boolean authorizeTier);
}
