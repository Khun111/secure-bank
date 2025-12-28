package com.example.authentication.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.authentication.model.LoanAccount;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.model.MasterAccount;
import com.example.authentication.repository.LoanAccountRepository;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.repository.MasterAccountRepository;
import com.example.authentication.repository.LoanTransactionRepository;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class FinalApprovalService {
    
    @Autowired 
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired 
    private LoanAccountRepository loanAccountRepo;
    
    
    
    @Autowired
    private LoanTransactionRepository loanTransactionRepo;
    
    @Autowired
    private LedgerService ledgerService;
    
    @Autowired
    private MasterAccountRepository masterAccountRepo;
    
    
    @Autowired
    private NotificationService notificationService;

    public void processFinalApproval(Long loanApplicationId, String approverNames) {
        LoanApplication loanApp = loanAppRepo.findById(loanApplicationId)
            .orElseThrow(() -> new RuntimeException("Loan application not found"));

        if (loanApp.getApprovalStatus() != LoanApplication.LoanApprovalStatus.PENDING_STAGE_3) {
            throw new RuntimeException("Loan must be in PENDING_STAGE_3 for final approval");
        }

        // MODULE 8: Create all required accounts
        createRequiredAccounts(loanApp, approverNames);
        
        // MODULE 9: Execute fund movements with proper accounting
        executeFundMovements(loanApp);

        // Update loan application status
        loanApp.setApprovalStatus(LoanApplication.LoanApprovalStatus.APPROVED);
        loanAppRepo.save(loanApp);

        // Send approval notification
        notificationService.sendLoanApprovedNotification(loanApp);
    }

    private void createRequiredAccounts(LoanApplication loanApp, String approverNames) {
        String baseAccountNumber = "LN" + loanApp.getId() + "_";
        
        // Create individual loan accounts with CORRECT statuses
        createAndSaveLoanAccount(loanApp, baseAccountNumber + "LOAN", LoanAccount.AccountType.LOAN_ACCOUNT, 
                               loanApp.getAmount(), approverNames, LoanAccount.LoanStatus.APPROVED);
        
        // Supporting accounts should use APPROVED status initially
        createAndSaveLoanAccount(loanApp, baseAccountNumber + "PENALTY", LoanAccount.AccountType.PENALTY_ACCOUNT, 
                               BigDecimal.ZERO, "SYSTEM", LoanAccount.LoanStatus.APPROVED);
        
        createAndSaveLoanAccount(loanApp, baseAccountNumber + "MANAGEMENT", LoanAccount.AccountType.MANAGEMENT_ACCOUNT, 
                               BigDecimal.ZERO, "SYSTEM", LoanAccount.LoanStatus.APPROVED);
        
        createAndSaveLoanAccount(loanApp, baseAccountNumber + "INSURANCE", LoanAccount.AccountType.INSURANCE_ACCOUNT, 
                               BigDecimal.ZERO, "SYSTEM", LoanAccount.LoanStatus.APPROVED);
        
        createAndSaveLoanAccount(loanApp, baseAccountNumber + "INTEREST", LoanAccount.AccountType.INTEREST_ACCOUNT, 
                               BigDecimal.ZERO, "SYSTEM", LoanAccount.LoanStatus.APPROVED);
    
        if (loanApp.getLoanType() == LoanApplication.LoanType.BUSINESS) {
            createAndSaveLoanAccount(loanApp, baseAccountNumber + "SEARCH", LoanAccount.AccountType.SEARCH_ACCOUNT, 
                                   BigDecimal.ZERO, "SYSTEM", LoanAccount.LoanStatus.APPROVED);
        }
    }
    private void createAndSaveLoanAccount(LoanApplication loanApp, String accountNumber, 
                                        LoanAccount.AccountType accountType, BigDecimal amount, 
                                        String approverNames, LoanAccount.LoanStatus status) {
        LoanAccount account = new LoanAccount();
        account.setLoanAccountNumber(accountNumber);
        account.setLoanApplication(loanApp);
        account.setAccountType(accountType);
        account.setTotalLoanAmount(amount);
        account.setPrincipalAmount(amount);
        account.setInterestRate(BigDecimal.ZERO);
        // Initialize current balance to zero; actual disbursement updates it
        account.setCurrentBalance(BigDecimal.ZERO);
        account.setStatus(status);
        account.setApprovalNames(approverNames);
        loanAccountRepo.save(account);
    }

    private void executeFundMovements(LoanApplication loanApp) {
        BigDecimal totalAmount = loanApp.getAmount();
        
        // Calculate fees (1% each)
        BigDecimal managementFee = totalAmount.multiply(new BigDecimal("0.01"));
        BigDecimal insuranceFee = totalAmount.multiply(new BigDecimal("0.01"));
        BigDecimal netAmount = totalAmount.subtract(managementFee).subtract(insuranceFee);

        String loanAccountNumber = "LN" + loanApp.getId() + "_LOAN";

        // 1. Debit Master Loan Account, Credit Individual Loan Account
        transferBetweenMasterAndIndividual("ML001", loanAccountNumber, totalAmount, 
                                         "Loan Principal Disbursement", loanApp);
        
        // Record the disbursement as a dedicated loan transaction (tracks total disbursed and net)
        try {
            com.example.authentication.model.LoanTransaction loanTxn = new com.example.authentication.model.LoanTransaction();
            loanTxn.setLoanApplication(loanApp);
            loanTxn.setLoanAccountNumber(loanAccountNumber);
            loanTxn.setDisbursedAmount(totalAmount);
            loanTxn.setNetDisbursedAmount(netAmount);
            loanTxn.setDisbursementDate(LocalDateTime.now());
            loanTxn.setNotes("Initial loan disbursement recorded. Net after fees: " + netAmount);
            loanTransactionRepo.save(loanTxn);
        } catch (Exception e) {
            log.warn("Failed to persist loan transaction record for loan {}: {}", loanApp.getId(), e.getMessage());
        }

        // 2. Debit Individual Loan Account, Credit Individual Management Account
        transferBetweenIndividualAccounts(loanAccountNumber, "LN" + loanApp.getId() + "_MANAGEMENT", managementFee,
                                        "Management Fee (1%)", loanApp);
        
        // 3. Transfer from Individual Management Account to Master Management Account
        transferBetweenIndividualAndMaster("LN" + loanApp.getId() + "_MANAGEMENT", "MM001", managementFee,
                                         "Management Fee Transfer", loanApp);

        // 4. Debit Individual Loan Account, Credit Individual Insurance Account
        transferBetweenIndividualAccounts(loanAccountNumber, "LN" + loanApp.getId() + "_INSURANCE", insuranceFee,
                                        "Insurance Fee (1%)", loanApp);
        
        // 5. Transfer from Individual Insurance Account to Master Insurance Account
        transferBetweenIndividualAndMaster("LN" + loanApp.getId() + "_INSURANCE", "MI001", insuranceFee,
                                         "Insurance Fee Transfer", loanApp);

        // 6. For BUSINESS LOANS: Search Fee
        if (loanApp.getLoanType() == LoanApplication.LoanType.BUSINESS) {
            BigDecimal searchFee = new BigDecimal("10000.00");
            transferBetweenIndividualAccounts(loanAccountNumber, "LN" + loanApp.getId() + "_SEARCH", searchFee,
                                            "Search Fee", loanApp);
            netAmount = netAmount.subtract(searchFee);
        }

        // 7. Final disbursement remains in the individual loan account (no commercial account involvement).
        // The earlier steps already credited the individual loan account and deducted fees,
        // so the loan account now reflects the net disbursed amount. We intentionally do not
        // transfer to any commercial/customer account here.

        // Update loan account status to DISBURSED
        updateLoanAccountStatusToDisbursed(loanAccountNumber);
    }

    private void transferBetweenMasterAndIndividual(String masterAccountNumber, String individualAccountNumber, 
                                                  BigDecimal amount, String description, LoanApplication loanApp) {
        // Debit Master Account
        MasterAccount masterAccount = masterAccountRepo.findByAccountNumber(masterAccountNumber)
            .orElseThrow(() -> new RuntimeException("Master account not found: " + masterAccountNumber));
        masterAccount.setBalance(masterAccount.getBalance().subtract(amount));
        masterAccountRepo.save(masterAccount);

        // Credit Individual Account
        LoanAccount individualAccount = loanAccountRepo.findByLoanAccountNumber(individualAccountNumber)
            .stream().findFirst().orElseThrow(() -> new RuntimeException("Individual account not found: " + individualAccountNumber));
        individualAccount.setCurrentBalance(individualAccount.getCurrentBalance().add(amount));
        loanAccountRepo.save(individualAccount);

        createAndSaveLedgerEntry(description, masterAccountNumber, individualAccountNumber, amount, loanApp);
    }

    private void transferBetweenIndividualAndMaster(String individualAccountNumber, String masterAccountNumber, 
                                                  BigDecimal amount, String description, LoanApplication loanApp) {
        // Debit Individual Account
        LoanAccount individualAccount = loanAccountRepo.findByLoanAccountNumber(individualAccountNumber)
            .stream().findFirst().orElseThrow(() -> new RuntimeException("Individual account not found: " + individualAccountNumber));
        individualAccount.setCurrentBalance(individualAccount.getCurrentBalance().subtract(amount));
        loanAccountRepo.save(individualAccount);

        // Credit Master Account
        MasterAccount masterAccount = masterAccountRepo.findByAccountNumber(masterAccountNumber)
            .orElseThrow(() -> new RuntimeException("Master account not found: " + masterAccountNumber));
        masterAccount.setBalance(masterAccount.getBalance().add(amount));
        masterAccountRepo.save(masterAccount);

        createAndSaveLedgerEntry(description, individualAccountNumber, masterAccountNumber, amount, loanApp);
    }

    private void transferBetweenIndividualAccounts(String fromAccount, String toAccount, BigDecimal amount,
                                                 String description, LoanApplication loanApp) {
        // Debit From Account (if it's a loan account)
        if (fromAccount.startsWith("LN")) {
            LoanAccount fromLoanAccount = loanAccountRepo.findByLoanAccountNumber(fromAccount)
                .stream().findFirst().orElseThrow(() -> new RuntimeException("Account not found: " + fromAccount));
            fromLoanAccount.setCurrentBalance(fromLoanAccount.getCurrentBalance().subtract(amount));
            loanAccountRepo.save(fromLoanAccount);
        }

        // Credit To Account (if it's a loan account)
        if (toAccount.startsWith("LN")) {
            LoanAccount toLoanAccount = loanAccountRepo.findByLoanAccountNumber(toAccount)
                .stream().findFirst().orElseThrow(() -> new RuntimeException("Account not found: " + toAccount));
            toLoanAccount.setCurrentBalance(toLoanAccount.getCurrentBalance().add(amount));
            loanAccountRepo.save(toLoanAccount);
        }

        createAndSaveLedgerEntry(description, fromAccount, toAccount, amount, loanApp);
    }

    private void updateLoanAccountStatusToDisbursed(String loanAccountNumber) {
        LoanAccount loanAccount = loanAccountRepo.findByLoanAccountNumber(loanAccountNumber)
            .stream().findFirst().orElseThrow(() -> new RuntimeException("Loan account not found: " + loanAccountNumber));
        loanAccount.setStatus(LoanAccount.LoanStatus.DISBURSED);
        loanAccountRepo.save(loanAccount);
        log.info("Loan account {} status updated to DISBURSED", loanAccountNumber);
    }

    private void createAndSaveLedgerEntry(String particulars, String fromAccount, String toAccount, 
                                        BigDecimal amount, LoanApplication loanApp) {
        // Delegate ledger row creation to LedgerService which ensures balanced entries.
        ledgerService.recordTransfer(particulars, fromAccount, toAccount, amount, loanApp);
    }
}