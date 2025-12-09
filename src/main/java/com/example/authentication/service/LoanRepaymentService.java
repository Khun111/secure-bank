package com.example.authentication.service;

import com.example.authentication.model.*;
import com.example.authentication.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
@Slf4j
public class LoanRepaymentService {
    
    @Autowired 
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired 
    private LoanAccountRepository loanAccountRepo;
    
    @Autowired 
    private TransactionLedgerRepository ledgerRepo;

    @Autowired
    private LedgerService ledgerService;
    
    @Autowired
    private MasterAccountRepository masterAccountRepo;
    
    @Autowired
    private CommercialAccountService commercialAccountService;
    
    @Autowired
    private LoanBalanceService balanceService;
    
    @Autowired
    private AdminConfigurationService adminConfigService;

    // Manual repayment for loans ≤ ₦1,000,000
    public void processManualRepayment(Long loanAppId, BigDecimal amount) {
        LoanApplication loanApp = loanAppRepo.findById(loanAppId)
            .orElseThrow(() -> new RuntimeException("Loan application not found"));
        
        BigDecimal interestRate = getInterestRate();
        BigDecimal monthlyInterest = calculateMonthlyInterest(loanApp, interestRate);
        BigDecimal principalPortion = amount.subtract(monthlyInterest);
        
        if (principalPortion.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Repayment amount must cover at least the interest");
        }
    
        // Update main loan balance (principal reduction)
        balanceService.updateBalanceAfterRepayment(loanAppId, principalPortion);
        
        // Transfer principal from LOAN account to Master Loan Account
        transferBetweenAccounts("LN" + loanAppId + "_LOAN", "ML001", principalPortion, 
                               "Manual Loan Repayment - Principal", loanApp);
        
        // Transfer interest: Loan -> User Interest Account -> Master Interest Account
        transferBetweenAccounts("LN" + loanAppId + "_LOAN", "LN" + loanAppId + "_INTEREST", monthlyInterest,
                               "Manual Loan Repayment - Interest (to user interest)", loanApp);
        transferBetweenAccounts("LN" + loanAppId + "_INTEREST", "MINT001", monthlyInterest,
                               "Interest Transfer to Master", loanApp);
        
        log.info("Manual repayment of {} processed for loan: {} (Principal: {}, Interest: {})", 
                 amount, loanAppId, principalPortion, monthlyInterest);
    }
    // DAILY scheduler for penalties and automatic repayments
    @Scheduled(cron = "0 07 16 * * ?", zone = "Africa/Lagos") // Daily at midnight
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void processDailyRepaymentsAndPenalties() {
        LocalDate today = LocalDate.now();

        // Get loans that are overdue (maturity date exceeded)
        List<LoanApplication> overdueLoans = loanAppRepo.findByMaturityDateBefore(today);

        for (LoanApplication loan : overdueLoans) {
            // Process each loan in its own transaction to avoid a single failure rolling back the whole batch
            try {
                processSingleLoanTransactional(loan, today);
            } catch (Exception e) {
                // This should not stop processing other loans; log and continue
                log.error("Unexpected error when processing loan {}: {}", loan.getId(), e.getMessage());
            }
        }

        log.info("Daily repayment and penalty processing completed for {} overdue loans", overdueLoans.size());
    }

    /**
     * Process a single loan inside its own transaction. Public so Spring can proxy the transactional boundary.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processSingleLoanTransactional(LoanApplication loan, LocalDate today) {
        try {
            // Ensure a LOAN account exists for this application before processing
            var loanAccList = loanAccountRepo.findByLoanApplicationIdAndAccountType(loan.getId(), LoanAccount.AccountType.LOAN_ACCOUNT);
            if (loanAccList == null || loanAccList.isEmpty()) {
                log.warn("Skipping processing for loan {}: Loan account not found", loan.getId());
                return;
            }

            if (isLoanFullyPaid(loan.getId())) {
                return;
            }

            long daysOverdue = calculateDaysOverdue(loan.getMaturityDate(), today);

            if (daysOverdue > 0) {
                processDailyPenaltyCharge(loan, daysOverdue);
            }

            if (isLoanOverdueForRepayment(loan, today)) {
                processAutomaticRepayment(loan);
            }
        } catch (Exception e) {
            // Log and rethrow to allow this REQUIRES_NEW transaction to rollback without affecting others
            log.error("Failed processing for loan {}: {}", loan.getId(), e.getMessage());
            throw e;
        }
    }

    private void processDailyPenaltyCharge(LoanApplication loan, long daysOverdue) {
        BigDecimal currentBalance = balanceService.getCurrentBalance(loan.getId());
        BigDecimal dailyPenaltyRate = getPenaltyRate();
        
        BigDecimal dailyPenaltyAmount = currentBalance.multiply(dailyPenaltyRate);

        // Charge only ONE day's penalty per scheduler run; scheduler runs daily.
        if (dailyPenaltyAmount.compareTo(new BigDecimal("1.00")) >= 0) {
            // Avoid duplicates: check if a debit penalty with same amount and inflow exists today
            LocalDate today = LocalDate.now();
            List<TransactionLedger> todayMatches = ledgerRepo.findByLoanAccountNumberAndTransactionDateBetween(
                    "LN" + loan.getId() + "_LOAN",
                    today.atStartOfDay(),
                    today.atTime(23, 59, 59)
            ).stream()
            .filter(tx -> tx.getParticulars() != null && tx.getParticulars().toLowerCase().contains("penalty"))
            .filter(tx -> tx.getParticularType() != null && tx.getParticularType().equals("D"))
            .filter(tx -> {
                if (tx.getAmount() == null) return false;
                BigDecimal txAmtRounded = tx.getAmount().setScale(2, RoundingMode.HALF_UP);
                BigDecimal expectedRounded = dailyPenaltyAmount.setScale(2, RoundingMode.HALF_UP);
                return txAmtRounded.compareTo(expectedRounded) == 0;
            })
            .filter(tx -> tx.getInflowAccount() != null && tx.getInflowAccount().equals("LN" + loan.getId() + "_LOAN"))
            .toList();

            if (todayMatches.isEmpty()) {
                // FIRST: Debit the main loan account balance by one day's penalty
                balanceService.updateBalanceAfterPenalty(loan.getId(), dailyPenaltyAmount);

                // SECOND: Transfer to penalty accounts (user penalty account then master penalty)
                transferBetweenAccounts("LN" + loan.getId() + "_LOAN", "LN" + loan.getId() + "_PENALTY",
                        dailyPenaltyAmount, "Penalty Charge Transfer", loan);

                transferBetweenAccounts("LN" + loan.getId() + "_PENALTY", "MP001", dailyPenaltyAmount,
                        "Penalty Charge Transfer to Master", loan);

                log.info("Applied 1 day penalty of {} to loan {} (Balance: {})",
                        dailyPenaltyAmount, loan.getId(), currentBalance);
            } else {
                log.info("Skipping duplicate penalty for loan {} today; existing entries found", loan.getId());
            }
        }
    }
    private void processAutomaticRepayment(LoanApplication loan) {
        // Skip fully paid loans
        if (isLoanFullyPaid(loan.getId())) {
            log.info("Skipping automatic repayment for fully paid loan: {}", loan.getId());
            return;
        }

        if (loan.getUser().getRole() != User.Role.USER) {
            log.warn("Skipping automatic repayment for non-customer user: {}", loan.getUser().getId());
            return;
        }

        // For overdue loans attempt to deduct the full outstanding amount (principal + interest).
        // If insufficient funds are available in the loan account, deduct whatever is available and allocate:
        // 1) interest portion first, then 2) principal portion.
        BigDecimal availableAmount = balanceService.getCurrentBalance(loan.getId());
        BigDecimal outstandingAmount = balanceService.getOutstandingTotalRepayment(loan.getId());

        if (availableAmount.compareTo(BigDecimal.ZERO) <= 0) {
            processInsufficientFundsPenalty(loan);
            log.warn("No available balance in loan account for automatic repayment: {}", loan.getId());
            return;
        }

        BigDecimal toDeduct = availableAmount.min(outstandingAmount);

        // Compute remaining interest and allocate to interest first
        BigDecimal remainingInterest = balanceService.getRemainingInterest(loan.getId());
        BigDecimal interestDeduct = toDeduct.min(remainingInterest);
        BigDecimal principalDeduct = toDeduct.subtract(interestDeduct).max(BigDecimal.ZERO);

        // Update loan balance (reduce by total deducted)
        balanceService.updateBalanceAfterRepayment(loan.getId(), toDeduct);

        // Move interest portion if any: Loan -> User Interest -> Master Interest
        if (interestDeduct.compareTo(BigDecimal.ZERO) > 0) {
            transferBetweenAccounts("LN" + loan.getId() + "_LOAN", "LN" + loan.getId() + "_INTEREST",
                    interestDeduct, "Overdue Repayment - Interest (to user interest)", loan);
            transferBetweenAccounts("LN" + loan.getId() + "_INTEREST", "MINT001",
                    interestDeduct, "Interest Transfer to Master", loan);
        }

        // Move principal portion if any: Loan -> Master Loan
        if (principalDeduct.compareTo(BigDecimal.ZERO) > 0) {
            transferBetweenAccounts("LN" + loan.getId() + "_LOAN", "ML001", principalDeduct,
                    "Overdue Repayment - Principal", loan);
        }

        log.info("Automatic overdue repayment attempted for loan {}: deducted {} (interest: {}, principal: {})",
                loan.getId(), toDeduct, interestDeduct, principalDeduct);
    }
    private void processInsufficientFundsPenalty(LoanApplication loan) {
        BigDecimal penaltyAmount = new BigDecimal("5000.00");
        
        // Debit individual penalty account, credit master penalty account
        transferBetweenAccounts("LN" + loan.getId() + "_PENALTY", "MP001", penaltyAmount,
                               "Insufficient Funds Penalty", loan);
        
        log.info("Applied insufficient funds penalty of {} to loan: {}", penaltyAmount, loan.getId());
    }

    private long calculateDaysOverdue(LocalDate maturityDate, LocalDate today) {
        // Calculate days between maturity date and yesterday (since we run at midnight)
        LocalDate yesterday = today.minusDays(1);
        
        if (maturityDate.isAfter(yesterday)) {
            return 0; // Not overdue yet
        }
        
        return java.time.temporal.ChronoUnit.DAYS.between(maturityDate, yesterday) + 1;
    }

    private boolean isPenaltyAppliedToday(Long loanAppId) {
        LocalDate today = LocalDate.now();
        List<TransactionLedger> todayPenalties = ledgerRepo.findByLoanAccountNumberAndTransactionDateBetween(
            "LN" + loanAppId + "_LOAN", 
            today.atStartOfDay(),
            today.atTime(23, 59, 59)
        );
        
        // Check if any transaction today contains "Penalty" in particulars
        return todayPenalties.stream()
            .anyMatch(tx -> tx.getParticulars() != null && tx.getParticulars().contains("Penalty"));
    }

    private BigDecimal calculateMonthlyRepayment(LoanApplication loan) {
        BigDecimal principal = loan.getAmount(); // FULL principal
        BigDecimal interestRate = getInterestRate();
        Integer durationMonths = loan.getDurationMonths() != null ? loan.getDurationMonths() : 12;
        
        // Use 15% as MONTHLY interest rate
        BigDecimal monthlyInterestRate = interestRate.divide(new BigDecimal("100")); // 0.15 for 15%
        
        // Monthly interest on full principal
        BigDecimal monthlyInterest = principal.multiply(monthlyInterestRate);
        
        // Monthly principal payment
        BigDecimal monthlyPrincipal = principal.divide(new BigDecimal(durationMonths), 2, RoundingMode.HALF_UP);
        
        return monthlyPrincipal.add(monthlyInterest);
    }
    
    private BigDecimal calculateMonthlyInterest(LoanApplication loan, BigDecimal interestRate) {
        // Use FULL original principal for interest calculation, not current balance
        BigDecimal originalPrincipal = loan.getAmount();
        BigDecimal monthlyInterestRate = interestRate.divide(new BigDecimal("100")); // 0.15 for 15%
        return originalPrincipal.multiply(monthlyInterestRate).setScale(2, RoundingMode.HALF_UP);
    }
    
    private void updateIndividualInterestAccount(LoanApplication loan, BigDecimal interestAmount) {
        String interestAccountNumber = "LN" + loan.getId() + "_INTEREST";
        LoanAccount interestAccount = loanAccountRepo.findByLoanAccountNumber(interestAccountNumber)
            .stream().findFirst().orElseThrow(() -> new RuntimeException("Interest account not found"));
        
        interestAccount.setCurrentBalance(interestAccount.getCurrentBalance().add(interestAmount));
        loanAccountRepo.save(interestAccount);
    }

    private BigDecimal getInterestRate() {
        // Get from fee configuration
        FeeConfiguration interestFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.INTEREST_FEE);
        return interestFee.getPercentageValue();
    }

    private BigDecimal getPenaltyRate() {
        // Get from fee configuration - 0.05% per day
        FeeConfiguration penaltyFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.PENALTY_FEE);
        return penaltyFee.getPercentageValue().divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP);
    }

    private boolean isLoanFullyPaid(Long loanAppId) {
        BigDecimal currentBalance = balanceService.getCurrentBalance(loanAppId);
        return currentBalance.compareTo(BigDecimal.ZERO) <= 0;
    }

    private boolean isLoanOverdueForRepayment(LoanApplication loan, LocalDate today) {
        // Check if loan is overdue (maturity date passed)
        if (today.isAfter(loan.getMaturityDate())) {
            // For overdue loans, process repayment every time scheduler runs
            return true;
        }
        return false;
    }

    private void transferBetweenAccounts(String fromAccount, String toAccount, BigDecimal amount,
                                       String description, LoanApplication loanApp) {
        // Update balances where appropriate (keep main LOAN account updates performed by caller)
        try {
            // Handle LoanAccount updates for non-main loan accounts (e.g., PENALTY, INTEREST, MANAGEMENT)
            if (fromAccount != null && fromAccount.startsWith("LN") && !fromAccount.endsWith("_LOAN")) {
                var fromAccList = loanAccountRepo.findByLoanAccountNumber(fromAccount);
                if (!fromAccList.isEmpty()) {
                    var fromAcc = fromAccList.get(0);
                    fromAcc.setCurrentBalance(fromAcc.getCurrentBalance().subtract(amount));
                    loanAccountRepo.save(fromAcc);
                }
            }

            if (toAccount != null && toAccount.startsWith("LN") && !toAccount.endsWith("_LOAN")) {
                var toAccList = loanAccountRepo.findByLoanAccountNumber(toAccount);
                if (!toAccList.isEmpty()) {
                    var toAcc = toAccList.get(0);
                    toAcc.setCurrentBalance(toAcc.getCurrentBalance().add(amount));
                    loanAccountRepo.save(toAcc);
                }
            }

            // Handle MasterAccount updates
            if (fromAccount != null && (fromAccount.startsWith("ML") || fromAccount.startsWith("MP") ||
                    fromAccount.startsWith("MM") || fromAccount.startsWith("MI") || fromAccount.startsWith("MINT"))) {
                var master = masterAccountRepo.findByAccountNumber(fromAccount).orElse(null);
                if (master != null) {
                    master.setBalance(master.getBalance().subtract(amount));
                    masterAccountRepo.save(master);
                }
            }

            if (toAccount != null && (toAccount.startsWith("ML") || toAccount.startsWith("MP") ||
                    toAccount.startsWith("MM") || toAccount.startsWith("MI") || toAccount.startsWith("MINT"))) {
                var master = masterAccountRepo.findByAccountNumber(toAccount).orElse(null);
                if (master != null) {
                    master.setBalance(master.getBalance().add(amount));
                    masterAccountRepo.save(master);
                }
            }
        } catch (Exception e) {
            log.warn("Error updating balances for transfer {} -> {} : {}", fromAccount, toAccount, e.getMessage());
        }

        // Create ledger entries (balanced) via LedgerService
        createAndSaveLedgerEntry(description, fromAccount, toAccount, amount, loanApp);
    }

    private void createAndSaveLedgerEntry(String particulars, String fromAccount, String toAccount, 
                                        BigDecimal amount, LoanApplication loanApp) {
        ledgerService.recordTransfer(particulars, fromAccount, toAccount, amount, loanApp);
    }

    private TransactionLedger createLedgerEntry(String particulars, String inflowAccount, String destinationAccount,
                                              BigDecimal amount, String particularType, String accountName,
                                              LoanApplication loanApp) {
        TransactionLedger entry = new TransactionLedger();
        entry.setParticulars(particulars);
        entry.setInflowAccount(inflowAccount);
        entry.setDestinationAccount(destinationAccount);
        entry.setParticularType(particularType);
        entry.setTransactionDate(LocalDateTime.now());
        entry.setAccountName(accountName);
        entry.setAmount(amount);
        entry.setLoanAccountNumber("LN" + loanApp.getId() + "_LOAN");
        return entry;
    }
}