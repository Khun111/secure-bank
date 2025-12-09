package com.example.authentication.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.authentication.model.FeeConfiguration;
import com.example.authentication.repository.FeeConfigurationRepository;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

@Service
@Transactional
@Slf4j
public class AdminConfigurationService {
    
    @Autowired
    private FeeConfigurationRepository feeConfigRepo;

    public void initializeDefaultFees() {
        if (feeConfigRepo.count() == 0) {
            // Use BigDecimal.ZERO instead of null for percentage fields
            createFee(FeeConfiguration.FeeType.MANAGEMENT_FEE, new BigDecimal("1.00"), BigDecimal.ZERO);
            createFee(FeeConfiguration.FeeType.INSURANCE_FEE, new BigDecimal("1.00"), BigDecimal.ZERO);
            createFee(FeeConfiguration.FeeType.PENALTY_FEE, new BigDecimal("0.05"), BigDecimal.ZERO);
            createFee(FeeConfiguration.FeeType.SEARCH_FEE, BigDecimal.ZERO, new BigDecimal("10000.00"));
            createFee(FeeConfiguration.FeeType.INTEREST_FEE, new BigDecimal("15.00"), BigDecimal.ZERO);
            
            log.info("Default fee configurations initialized");
        }
    }
    
    private void createFee(FeeConfiguration.FeeType feeType, BigDecimal percentage, BigDecimal fixed) {
        FeeConfiguration feeConfig = new FeeConfiguration();
        feeConfig.setFeeType(feeType);
        feeConfig.setPercentageValue(percentage);
        feeConfig.setFixedValue(fixed);
        feeConfig.setActive(true);
        feeConfigRepo.save(feeConfig);
    }
    
    public void updateFeeConfiguration(FeeConfiguration.FeeType feeType, BigDecimal percentage, BigDecimal fixed) {
        FeeConfiguration existingConfig = feeConfigRepo.findByFeeType(feeType)
            .orElse(new FeeConfiguration());
            
        existingConfig.setFeeType(feeType);
        existingConfig.setPercentageValue(percentage != null ? percentage : BigDecimal.ZERO);
        existingConfig.setFixedValue(fixed != null ? fixed : BigDecimal.ZERO);
        existingConfig.setActive(true);
        
        feeConfigRepo.save(existingConfig);
    }
    
    public FeeConfiguration getFeeConfiguration(FeeConfiguration.FeeType feeType) {
        return feeConfigRepo.findByFeeType(feeType).orElseGet(() -> {
            // Defensive: create and persist a sensible default if configuration is missing (prevents scheduler failures)
            FeeConfiguration fallback = new FeeConfiguration();
            fallback.setFeeType(feeType);
            switch (feeType) {
                case MANAGEMENT_FEE -> {
                    fallback.setPercentageValue(new java.math.BigDecimal("1.00"));
                    fallback.setFixedValue(java.math.BigDecimal.ZERO);
                }
                case INSURANCE_FEE -> {
                    fallback.setPercentageValue(new java.math.BigDecimal("1.00"));
                    fallback.setFixedValue(java.math.BigDecimal.ZERO);
                }
                case PENALTY_FEE -> {
                    fallback.setPercentageValue(new java.math.BigDecimal("0.05"));
                    fallback.setFixedValue(java.math.BigDecimal.ZERO);
                }
                case INTEREST_FEE -> {
                    fallback.setPercentageValue(new java.math.BigDecimal("15.00"));
                    fallback.setFixedValue(java.math.BigDecimal.ZERO);
                }
                case SEARCH_FEE -> {
                    fallback.setPercentageValue(java.math.BigDecimal.ZERO);
                    fallback.setFixedValue(new java.math.BigDecimal("10000.00"));
                }
                default -> {
                    fallback.setPercentageValue(java.math.BigDecimal.ZERO);
                    fallback.setFixedValue(java.math.BigDecimal.ZERO);
                }
            }
            fallback.setActive(true);
            feeConfigRepo.save(fallback);
            log.warn("Created fallback fee configuration for {} with defaults", feeType);
            return fallback;
        });
    }
}