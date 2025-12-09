package com.example.authentication.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.service.FinalApprovalService;

@RestController
@RequestMapping("/api/loan-approvals")
public class FinalApprovalController {
    
    @Autowired 
    private FinalApprovalService finalApprovalService;

    @PostMapping("/{loanAppId}/final-approve")
    public ResponseEntity<ApiResponse<String>> finalApproveLoan(
            @PathVariable Long loanAppId,
            @RequestParam String approverNames) {
        
        try {
            finalApprovalService.processFinalApproval(loanAppId, approverNames);
            return ResponseEntity.ok(ApiResponse.success("Loan finally approved and accounts created"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
