package com.example.authentication.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.example.authentication.model.LoanApplication.LoanApprovalStatus;
import com.example.authentication.model.LoanApplication.LoanType;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationResponse {
    private Long id;

    private Long userId;
    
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

    private String businessName;

    private String businessAddress;

    private Integer approverStage = 1;
}
