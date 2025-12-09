package com.example.authentication.controller;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.service.LoanBalanceService;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/user/loans")
@Slf4j
public class UserLoansController {
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private LoanBalanceService balanceService;

    /**
     * Get all loans for a specific user
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getUserLoans(@PathVariable Long userId) {
        try {
            List<LoanApplication> userLoans = loanAppRepo.findAllByUserId(userId);
            
            List<Map<String, Object>> loanSummaries = userLoans.stream()
                .map(loan -> {
                    Map<String, Object> summary = new HashMap<>();
                    summary.put("loanApplication", mapLoanApplication(loan));
                    
                    try {
                        Map<String, Object> progress = balanceService.getRepaymentProgress(loan.getId());
                        summary.put("repaymentProgress", progress);
                    } catch (Exception e) {
                        summary.put("repaymentProgress", Collections.emptyMap());
                    }
                    
                    return summary;
                })
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(ApiResponse.success("User loans retrieved", loanSummaries));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private Map<String, Object> mapLoanApplication(LoanApplication loanApp) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", loanApp.getId());
        mapped.put("loanType", loanApp.getLoanType());
        mapped.put("amount", loanApp.getAmount());
        mapped.put("startDate", loanApp.getStartDate());
        mapped.put("maturityDate", loanApp.getMaturityDate());
        mapped.put("approvalStatus", loanApp.getApprovalStatus());
        mapped.put("status", getOverallLoanStatus(loanApp));
        mapped.put("applicantName", loanApp.getApplicantName());
        mapped.put("createdAt", loanApp.getCreatedAt());
        return mapped;
    }

    private String getOverallLoanStatus(LoanApplication loanApp) {
        if (loanApp.getApprovalStatus() == LoanApplication.LoanApprovalStatus.REJECTED) {
            return "REJECTED";
        } else if (loanApp.getApprovalStatus() == LoanApplication.LoanApprovalStatus.APPROVED) {
            return "ACTIVE";
        } else {
            return "PENDING_APPROVAL";
        }
    }
}