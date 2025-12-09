package com.example.authentication.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.RepaymentRequest;
import com.example.authentication.model.TransactionLedger;
import com.example.authentication.repository.TransactionLedgerRepository;
import com.example.authentication.service.LoanRepaymentService;

@RestController
@RequestMapping("/api/repayments")
public class RepaymentController {
    
    @Autowired
    private LoanRepaymentService repaymentService;

    @Autowired
    private TransactionLedgerRepository ledgerRepo;

    @PostMapping("/manual/{loanAppId}")
    public ResponseEntity<ApiResponse<String>> processManualRepayment(
            @PathVariable Long loanAppId,
            @RequestBody RepaymentRequest request) {
        
        try {
            repaymentService.processManualRepayment(loanAppId, request.getAmount());
            return ResponseEntity.ok(ApiResponse.success("Repayment processed successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/{loanAppId}/history")
    public ResponseEntity<ApiResponse<List<TransactionLedger>>> getRepaymentHistory(
            @PathVariable Long loanAppId) {
        
        try {
            // Use the new repository method
            List<TransactionLedger> repayments = ledgerRepo.findByLoanAccountNumberAndParticularsContaining(
                "LN" + loanAppId + "_LOAN", 
                "Repayment"
            );
            
            return ResponseEntity.ok(ApiResponse.success("Repayment history retrieved", repayments));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    // Additional useful endpoint: Get all transactions for a loan
    @GetMapping("/{loanAppId}/transactions")
    public ResponseEntity<ApiResponse<List<TransactionLedger>>> getAllTransactions(
            @PathVariable Long loanAppId) {
        
        try {
            List<TransactionLedger> transactions = ledgerRepo.findByLoanAccountNumberContaining("LN" + loanAppId + "_");
            return ResponseEntity.ok(ApiResponse.success("Transactions retrieved", transactions));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}