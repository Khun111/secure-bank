package com.example.authentication.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Data;

@Entity
@Table(name = "loan_transactions")
@Data
public class LoanTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_application_id", nullable = false)
    private LoanApplication loanApplication;

    @Column(nullable = false)
    private String loanAccountNumber;

    @Column(nullable = false)
    private BigDecimal disbursedAmount;

    @Column(nullable = false)
    private BigDecimal netDisbursedAmount;

    private BigDecimal refundedAmount;

    private LocalDateTime disbursementDate;

    private LocalDateTime refundedAt;

    @Column(length = 1024)
    private String notes;
}


