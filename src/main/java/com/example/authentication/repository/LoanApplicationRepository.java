package com.example.authentication.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.authentication.model.LoanApplication;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    LoanApplication findByUserId(Long userId);
    List<LoanApplication> findAllByUserId(Long userId);
    List<LoanApplication> findAllByApprovalStatus(String approvalStatus);
    List<LoanApplication> findByMaturityDateBefore(LocalDate date);
}
