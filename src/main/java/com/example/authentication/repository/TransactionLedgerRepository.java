package com.example.authentication.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.authentication.model.TransactionLedger;

public interface TransactionLedgerRepository extends JpaRepository<TransactionLedger, Long> {
    List<TransactionLedger> findByLoanAccountNumber(String loanAccountNumber);
    List<TransactionLedger> findByInflowAccount(String inflowAccount);
    List<TransactionLedger> findByDestinationAccount(String destinationAccount);
    List<TransactionLedger> findByLoanAccountNumberAndTransactionDateBetween(
        String loanAccountNumber, 
        LocalDateTime startDate, 
        LocalDateTime endDate
    );
    List<TransactionLedger> findByLoanAccountNumberAndParticularsContaining(
        String loanAccountNumber, 
        String particulars
    );
    List<TransactionLedger> findByLoanAccountNumberContaining(String string);
    List<TransactionLedger> findByLoanAccountNumberAndParticularsContainingAndTransactionDateBetween(
        String loanAccountNumber, 
        String particulars,
        LocalDateTime startDate,
        LocalDateTime endDate
    );
    List<TransactionLedger> findAllByOrderByTransactionDateDesc();
    List<TransactionLedger> findTop50ByOrderByTransactionDateDesc();
    List<TransactionLedger> findByInflowAccountStartingWithOrDestinationAccountStartingWith(String inflowPrefix, String destinationPrefix);
    List<TransactionLedger> findByInflowAccountOrDestinationAccount(String inflowAccount, String destinationAccount);
}
