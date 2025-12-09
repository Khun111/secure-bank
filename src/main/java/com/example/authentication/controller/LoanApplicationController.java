package com.example.authentication.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.LoanApplicationRequest;
import com.example.authentication.dto.LoanApplicationResponse;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.service.LoanApplicationService;

@RestController
@RequestMapping("/api/loan-applications")
public class LoanApplicationController {
    @Autowired
    private LoanApplicationService loanApplicationService;
    @PostMapping
    public ResponseEntity<ApiResponse<LoanApplicationResponse>> createLoanApplication(@RequestBody LoanApplicationRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Loan application initiated", loanApplicationService.createLoanApplication(request)));
    }
    @GetMapping
    public ResponseEntity<ApiResponse<List<LoanApplicationResponse>>> getAllLoanApplications() {
        return ResponseEntity.ok(ApiResponse.success("Loans successfully retreived", loanApplicationService.getAllLoanApplications()));
    }
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LoanApplicationResponse>> getLoanApplicationById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Loans successfully retreived", loanApplicationService.getLoanApplicationById(id)));
    }
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LoanApplicationResponse>> updateLoanApplication(@PathVariable Long id, @RequestBody LoanApplicationRequest loanApplication) {
        return ResponseEntity.ok(ApiResponse.success("Loan application updated successfully", loanApplicationService.updateLoanApplication(loanApplication, id)));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLoanApplication(@PathVariable Long id) {
        loanApplicationService.deleteLoanApplication(id);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/user")
    public ResponseEntity<ApiResponse<List<LoanApplicationResponse>>> getLoanApplicationsByUserId(@RequestParam Long userId) {
        return ResponseEntity.ok(ApiResponse.success("Loans successfully retreived", loanApplicationService.getLoanApplicationsByUserId(userId)));
    }
}
