package com.example.authentication.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.authentication.model.LoanApplication;
import com.example.authentication.model.TransactionLedger;
import com.example.authentication.repository.TransactionLedgerRepository;

@Service
public class LedgerService {

    @Autowired
    private TransactionLedgerRepository ledgerRepo;

    /**
     * Record a balanced transfer as a pair of ledger entries (debit & credit).
     * This method only writes ledger rows; callers must update account balances separately.
     */
    public void recordTransfer(String particulars, String fromAccount, String toAccount, BigDecimal amount, LoanApplication loanApp) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        // Debit entry (D) - represents value leaving fromAccount
        TransactionLedger debit = new TransactionLedger();
        debit.setParticulars(particulars);
        debit.setInflowAccount(fromAccount);
        debit.setDestinationAccount(toAccount);
        debit.setParticularType("D");
        debit.setAccountName(fromAccount);
        debit.setAmount(amount);
        debit.setTransactionDate(LocalDateTime.now());
        if (loanApp != null) {
            debit.setLoanAccountNumber("LN" + loanApp.getId() + "_LOAN");
        }
        ledgerRepo.save(debit);

        // Credit entry (C) - represents value arriving at toAccount
        TransactionLedger credit = new TransactionLedger();
        credit.setParticulars(particulars);
        credit.setInflowAccount(fromAccount);
        credit.setDestinationAccount(toAccount);
        credit.setParticularType("C");
        credit.setAccountName(toAccount);
        credit.setAmount(amount);
        credit.setTransactionDate(LocalDateTime.now());
        if (loanApp != null) {
            credit.setLoanAccountNumber("LN" + loanApp.getId() + "_LOAN");
        }
        ledgerRepo.save(credit);
    }
}


