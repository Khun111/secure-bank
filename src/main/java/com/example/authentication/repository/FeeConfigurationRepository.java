package com.example.authentication.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.authentication.model.FeeConfiguration;
import com.example.authentication.model.FeeConfiguration.FeeType;


import java.util.Optional;


public interface FeeConfigurationRepository extends JpaRepository<FeeConfiguration, Long> {
    Optional<FeeConfiguration> findByFeeType(FeeType feeType);
    
}
