package com.example.authentication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

import com.example.authentication.model.LoanTransaction;

public interface LoanTransactionRepository extends JpaRepository<LoanTransaction, Long> {
    List<LoanTransaction> findByLoanApplicationId(Long loanApplicationId);
}


