package com.example.authentication.service;

import java.util.List;

import com.example.authentication.dto.LoanApplicationRequest;
import com.example.authentication.dto.LoanApplicationResponse;

public interface LoanApplicationService {
    LoanApplicationResponse createLoanApplication(LoanApplicationRequest request);
    LoanApplicationResponse getLoanApplicationById(Long loanApplicationId);
    LoanApplicationResponse updateLoanApplication(LoanApplicationRequest request, Long id);
    void deleteLoanApplication(Long loanApplicationId);
    List<LoanApplicationResponse> getAllLoanApplications();
    List<LoanApplicationResponse> getLoanApplicationsByUserId(Long userId); 
}
