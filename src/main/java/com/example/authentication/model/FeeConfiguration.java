package com.example.authentication.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "fee_configurations")
@Data
@NoArgsConstructor
public class FeeConfiguration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private FeeType feeType;

    @Column(nullable = false)
    private BigDecimal percentageValue; // For percentage-based fees

    @Column(nullable = true)
    private BigDecimal fixedValue; // For fixed amount fees

    @Column(nullable = false)
    private boolean isActive = true;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public enum FeeType {
        MANAGEMENT_FEE,      // 1% as specified
        INSURANCE_FEE,       // 1% as specified  
        INTEREST_FEE,        // Configurable interest
        PENALTY_FEE,         // 0.05% daily as specified (penalty)
        SEARCH_FEE           // ₦10,000 fixed for business loans
    }
}
