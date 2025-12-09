package com.example.authentication.service;

import com.example.authentication.model.MasterAccount;
import com.example.authentication.repository.MasterAccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
public class MasterAccountInitializer {
    
    @Autowired
    private MasterAccountRepository masterAccountRepo;

    @EventListener(ApplicationReadyEvent.class)
    public void initializeMasterAccounts() {
        createMasterAccount("ML001", "Master Loan Account", new BigDecimal("100000000.00"), MasterAccount.AccountType.MASTER_LOAN_ACCOUNT);
        createMasterAccount("MP001", "Master Penalty Account", BigDecimal.ZERO, MasterAccount.AccountType.MASTER_PENALTY_ACCOUNT);
        createMasterAccount("MM001", "Master Management Account", BigDecimal.ZERO, MasterAccount.AccountType.MASTER_MANAGEMENT_ACCOUNT);
        createMasterAccount("MI001", "Master Insurance Account", BigDecimal.ZERO, MasterAccount.AccountType.MASTER_INSURANCE_ACCOUNT);
        createMasterAccount("MINT001", "Master Interest Account", BigDecimal.ZERO, MasterAccount.AccountType.MASTER_INTEREST_ACCOUNT);
    }

    private void createMasterAccount(String accountNumber, String accountName, BigDecimal initialBalance, MasterAccount.AccountType accountType) {
        if (masterAccountRepo.findByAccountNumber(accountNumber).isEmpty()) {
            MasterAccount account = new MasterAccount();
            account.setAccountNumber(accountNumber);
            account.setAccountName(accountName);
            account.setBalance(initialBalance);
            account.setAccountType(accountType);
            masterAccountRepo.save(account);
        }
    }
}