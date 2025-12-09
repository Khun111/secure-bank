package com.example.authentication.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.example.authentication.model.LoanApplication.LoanType;

import lombok.Data;
import lombok.NoArgsConstructor;

import com.example.authentication.model.LoanApplication.LoanApprovalStatus;

@Data
@NoArgsConstructor
public class LoanApplicationRequest {
    private LoanType loanType;

    private BigDecimal amount;

    private LocalDate startDate;

    private LocalDate maturityDate;

    private Integer durationMonths;

    private LoanApprovalStatus approvalStatus;

    private String applicantName;

    private String applicantEmail;

    private String address;

    private List<String> guarantors = new ArrayList<>();

    private String validId;

    // Business Loan specific fields
    private String businessName;

    private String businessAddress;

    private String cacDocument;

    private String collateral;

    private String guarantorCheque;

    private Integer approverStage = 1;
}
