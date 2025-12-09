package com.example.authentication.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "loan_applications")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private LoanType loanType;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate maturityDate;

    @Column(nullable = true)
    private Integer durationMonths;

    // @Column(nullable = false)
    // @Enumerated(EnumType.STRING)
    // private LoanStatus status = LoanStatus.PENDING;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private LoanApprovalStatus approvalStatus = LoanApprovalStatus.PENDING_STAGE_1;

    @Column(nullable = false)
    private String applicantName;

    @Column(nullable = false)
    private String applicantEmail;

    @Column(nullable = true)
    private String address;

    @Column(nullable = true)
    private String nin;

    @Column(nullable = true)
    private String bvn;

    @ElementCollection
    @CollectionTable(name = "loan_guarantors", joinColumns = @JoinColumn(name = "loan_application_id"))
    @Column(name = "guarantor_email")
    private List<String> guarantors = new ArrayList<>();

    @Lob
    @Column(nullable = true, columnDefinition = "LONGTEXT")
    private String validId;

    // Business Loan specific fields
    @Column(nullable = true)
    private String businessName;

    @Column(nullable = true)
    private String businessAddress;

    @Lob
    @Column(nullable = true, columnDefinition = "LONGTEXT")
    private String cacDocument;

    @Lob
    @Column(nullable = true, columnDefinition = "LONGTEXT") // Only for BUSINESS loans
    private String collateral;

    @Lob
    @Column(nullable = true, columnDefinition = "LONGTEXT") // Only for BUSINESS loans
    private String guarantorCheque;

    @Column(nullable = false)
    private Integer approverStage = 1;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Relationships (managed from the owning side)
    @OneToMany(mappedBy = "loanApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanAccount> loanAccounts = new ArrayList<>();

    @OneToMany(mappedBy = "loanApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LoanRepayment> loanRepayments = new ArrayList<>();

    // Add these fields to LoanApplication.java
    @Column(nullable = true)
    private BigDecimal principalAmount;

    @Column(nullable = true)
    private BigDecimal interestRate;

    @Column(nullable = true, unique = true)
    private String loanAccountNumber; // Generated unique number

    // @Column(nullable = false)
    // @Enumerated(EnumType.STRING)
    // private LoanAccountStatus loanAccountStatus = LoanAccountStatus.PENDING;

    // public enum LoanAccountStatus {
    // PENDING, APPROVED, DISBURSED, REPAYMENT_ONGOING, REPAYMENT_COMPLETED
    // }

    // Enums for LoanType, LoanStatus, LoanApprovalStatus
    public enum LoanType {
        PERSONAL,
        BUSINESS
    }

    // public enum LoanStatus {
    // PENDING,
    // APPROVED,
    // REJECTED
    // }

    public enum LoanApprovalStatus {
        PENDING_STAGE_1,
        PENDING_STAGE_2,
        PENDING_STAGE_3,
        APPROVED,
        REJECTED
    }
}