package com.example.authentication.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.authentication.model.LoanAccount;
import com.example.authentication.model.LoanAccount.AccountType;
import com.example.authentication.model.LoanAccount.LoanStatus;
import com.example.authentication.model.LoanApplication;

import java.util.List;
import java.util.Optional;



public interface LoanAccountRepository extends JpaRepository<LoanAccount, Long> {
    List<LoanAccount> findByLoanAccountNumber(String loanAccountNumber);
    Optional<LoanAccount> findFirstByLoanAccountNumber(String loanAccountNumber);
    
    List<LoanAccount> findByLoanApplication(LoanApplication loanApplication);
    
    List<LoanAccount> findByAccountType(AccountType accountType);
    List<LoanAccount> findByStatus(LoanStatus status);
    List<LoanAccount> findByLoanApplicationIdAndAccountType(Long loanApplicationId, AccountType accountType);
    List<LoanAccount> findByLoanApplicationId(Long loanApplicationId);
}
