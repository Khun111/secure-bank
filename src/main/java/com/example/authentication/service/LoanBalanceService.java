package com.example.authentication.service;

import com.example.authentication.model.*;
import com.example.authentication.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@Slf4j
public class LoanBalanceService {
    
    @Autowired
    private LoanAccountRepository loanAccountRepo;
    
    @Autowired
    private TransactionLedgerRepository ledgerRepo;
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private AdminConfigurationService adminConfigService;

    /**
     * Get current balance for a loan
     */
    public BigDecimal getCurrentBalance(Long loanAppId) {
        LoanAccount loanAccount = getLoanAccount(loanAppId);
        return loanAccount.getCurrentBalance();
    }

    /**
     * Update balance after repayment
     */
    public void updateBalanceAfterRepayment(Long loanAppId, BigDecimal repaymentAmount) {
        LoanAccount loanAccount = getLoanAccount(loanAppId);
        
        BigDecimal newBalance = loanAccount.getCurrentBalance().subtract(repaymentAmount);
        
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Repayment amount exceeds loan balance");
        }
        
        loanAccount.setCurrentBalance(newBalance);
        loanAccountRepo.save(loanAccount);
        
        // CORRECT STATUS UPDATES:
        // Determine completion based on outstanding total repayment (principal + total interest)
        try {
            BigDecimal outstanding = getOutstandingTotalRepayment(loanAppId);
            BigDecimal totalRepaid = getTotalRepaymentsMade(loanAppId);

            if (outstanding.compareTo(BigDecimal.ZERO) == 0) {
                // Loan fully paid (all expected repayment covered)
                loanAccount.setStatus(LoanAccount.LoanStatus.REPAYMENT_COMPLETED);
                loanAccountRepo.save(loanAccount);
                log.info("Loan {} fully paid and marked as REPAYMENT_COMPLETED", loanAppId);
            } else if (totalRepaid.compareTo(BigDecimal.ZERO) > 0 && loanAccount.getStatus() == LoanAccount.LoanStatus.DISBURSED) {
                // Some repayment has been made, transition to ongoing
                loanAccount.setStatus(LoanAccount.LoanStatus.REPAYMENT_ONGOING);
                loanAccountRepo.save(loanAccount);
                log.info("Loan {} status updated to REPAYMENT_ONGOING", loanAppId);
            }
        } catch (Exception e) {
            // If any error occurs when computing outstanding amounts, log and keep existing status
            log.warn("Unable to reconcile repayment status for loan {}: {}", loanAppId, e.getMessage());
        }
    }
    /**
     * Get total repayments made so far
     */
    public BigDecimal getTotalRepaymentsMade(Long loanAppId) {
        List<TransactionLedger> repayments = ledgerRepo.findByLoanAccountNumberAndParticularsContaining(
            "LN" + loanAppId + "_LOAN", "Repayment"
        );
        
        return repayments.stream()
            .filter(txn -> "C".equals(txn.getParticularType())) // Credit entries to loan account
            .map(TransactionLedger::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Get actual repayment history (real payments made)
     */
    public List<Map<String, Object>> getActualRepaymentHistory(Long loanAppId) {
        List<TransactionLedger> repaymentTxns = ledgerRepo.findByLoanAccountNumberAndParticularsContaining(
            "LN" + loanAppId + "_LOAN", "Repayment"
        );
        
        return repaymentTxns.stream()
            .filter(txn -> "C".equals(txn.getParticularType())) // Credit entries to loan account
            .map(txn -> {
                Map<String, Object> repayment = new HashMap<>();
                repayment.put("date", txn.getTransactionDate());
                repayment.put("amount", txn.getAmount());
                repayment.put("type", txn.getParticulars());
                repayment.put("reference", "TXN_" + txn.getId());
                return repayment;
            })
            .collect(Collectors.toList());
    }

    /**
     * Get repayment progress summary
     */
    public Map<String, Object> getRepaymentProgress(Long loanAppId) {
        LoanAccount loanAccount = getLoanAccount(loanAppId);
        BigDecimal currentBalance = loanAccount.getCurrentBalance();
        BigDecimal totalAmount = loanAccount.getTotalLoanAmount();
        BigDecimal totalRepaid = getTotalRepaymentsMade(loanAppId);
        BigDecimal expectedMonthly = calculateExpectedMonthlyPayment(loanAppId);
        
        Map<String, Object> progress = new HashMap<>();
        progress.put("currentBalance", currentBalance);
        progress.put("totalAmount", totalAmount);
        progress.put("totalRepaid", totalRepaid);
        progress.put("expectedMonthlyPayment", expectedMonthly);
        
        // Calculate percentage paid
        if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal percentagePaid = totalRepaid.divide(totalAmount, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
            progress.put("percentagePaid", percentagePaid);
        } else {
            progress.put("percentagePaid", BigDecimal.ZERO);
        }
        
        progress.put("status", loanAccount.getStatus());
        progress.put("loanAccountNumber", loanAccount.getLoanAccountNumber());
        
        return progress;
    }

/**
 * Get detailed loan repayment breakdown with interest calculation
 */
public Map<String, Object> getLoanRepaymentBreakdown(Long loanAppId) {
    LoanApplication loanApp = loanAppRepo.findById(loanAppId)
        .orElseThrow(() -> new RuntimeException("Loan application not found"));
    
    LoanAccount loanAccount = getLoanAccount(loanAppId);
    BigDecimal currentBalance = loanAccount.getCurrentBalance();
    BigDecimal interestRate = getInterestRate();
    Integer remainingMonths = getRemainingPayments(loanAppId, calculateMonthlyRepayment(loanApp));
    
    // Use 15% as MONTHLY interest rate on FULL original principal
    BigDecimal monthlyInterestRate = interestRate.divide(new BigDecimal("100")); // 0.15 for 15%
    
    // Calculate monthly interest on FULL original principal (not current balance)
    BigDecimal originalPrincipal = loanApp.getAmount();
    BigDecimal monthlyInterest = originalPrincipal.multiply(monthlyInterestRate);
    
    // Calculate monthly principal payment
    BigDecimal monthlyPrincipal = originalPrincipal.divide(
        new BigDecimal(loanApp.getDurationMonths() != null ? loanApp.getDurationMonths() : 12), 
        2, RoundingMode.HALF_UP
    );
    
    BigDecimal monthlyPayment = monthlyPrincipal.add(monthlyInterest);
    
    Map<String, Object> breakdown = new HashMap<>();
    breakdown.put("currentBalance", currentBalance);
    breakdown.put("monthlyPayment", monthlyPayment);
    breakdown.put("interestPortion", monthlyInterest);
    breakdown.put("principalPortion", monthlyPrincipal);
    breakdown.put("interestRate", interestRate);
    breakdown.put("interestRateType", "MONTHLY");
    breakdown.put("remainingPayments", remainingMonths);
    breakdown.put("nextDueDate", calculateNextDueDate(loanApp));
    breakdown.put("isOverdue", isLoanOverdue(loanApp));
    
    if (isLoanOverdue(loanApp)) {
        long days = calculateDaysOverdue(loanApp.getMaturityDate(), LocalDate.now());
        breakdown.put("daysOverdue", days); // numeric count (days)
        breakdown.put("daysOverdueCount", days);
    }
    
    // Add repayment totals and remaining outstanding amount for clarity
    BigDecimal totalRepaid = getTotalRepaymentsMade(loanAppId);
    BigDecimal remaining = getOutstandingTotalRepayment(loanAppId);
    breakdown.put("totalRepaid", totalRepaid);
    breakdown.put("remaining", remaining);
    
    return breakdown;
}
    /**
     * Calculate remaining payments (how many months left)
     */
    public int getRemainingPayments(Long loanAppId, BigDecimal monthlyPayment) {
        BigDecimal currentBalance = getCurrentBalance(loanAppId);
        if (monthlyPayment.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return (int) Math.ceil(currentBalance.divide(monthlyPayment, 2, RoundingMode.HALF_UP).doubleValue());
    }

    /**
     * Calculate expected monthly payment based on original loan terms
     */
    public BigDecimal calculateExpectedMonthlyPayment(Long loanAppId) {
        LoanApplication loanApp = loanAppRepo.findById(loanAppId)
            .orElseThrow(() -> new RuntimeException("Loan application not found"));
        return calculateMonthlyRepayment(loanApp);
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

    private LocalDate calculateNextDueDate(LoanApplication loan) {
        LocalDate today = LocalDate.now();
        if (loan.getMaturityDate().isAfter(today)) {
            return loan.getMaturityDate();
        }
        
        // If overdue, next due date is 1st of next month
        return today.withDayOfMonth(1).plusMonths(1);
    }

    private boolean isLoanOverdue(LoanApplication loan) {
        return loan.getMaturityDate().isBefore(LocalDate.now());
    }

    /**
     * Get the total outstanding amount (total repayment remaining = totalRepayment - totalRepaid)
     */
    public BigDecimal getOutstandingTotalRepayment(Long loanAppId) {
        LoanApplication loanApp = loanAppRepo.findById(loanAppId)
            .orElseThrow(() -> new RuntimeException("Loan application not found"));

        BigDecimal principal = loanApp.getAmount();
        BigDecimal interestRate = getInterestRate();
        Integer durationMonths = loanApp.getDurationMonths() != null ? loanApp.getDurationMonths() : 12;

        BigDecimal monthlyInterest = principal.multiply(interestRate.divide(new BigDecimal("100")));
        BigDecimal totalInterest = monthlyInterest.multiply(new BigDecimal(durationMonths));
        BigDecimal totalRepayment = principal.add(totalInterest);

        BigDecimal totalRepaid = getTotalRepaymentsMade(loanAppId);
        BigDecimal outstanding = totalRepayment.subtract(totalRepaid);
        return outstanding.max(BigDecimal.ZERO);
    }

    /**
     * Get remaining interest not yet transferred to master (approximation)
     */
    public BigDecimal getRemainingInterest(Long loanAppId) {
        LoanApplication loanApp = loanAppRepo.findById(loanAppId)
            .orElseThrow(() -> new RuntimeException("Loan application not found"));

        BigDecimal principal = loanApp.getAmount();
        BigDecimal interestRate = getInterestRate();
        Integer durationMonths = loanApp.getDurationMonths() != null ? loanApp.getDurationMonths() : 12;

        BigDecimal monthlyInterest = principal.multiply(interestRate.divide(new BigDecimal("100")));
        BigDecimal totalInterest = monthlyInterest.multiply(new BigDecimal(durationMonths));

        // Sum interest amounts that have already been transferred to master interest account (MINT001)
        BigDecimal interestPaid = ledgerRepo.findByLoanAccountNumberContaining("LN" + loanAppId + "_")
            .stream()
            .filter(tx -> tx.getParticulars() != null && tx.getParticulars().toLowerCase().contains("interest"))
            .filter(tx -> "C".equals(tx.getParticularType()) && "MINT001".equals(tx.getDestinationAccount()))
            .map(TransactionLedger::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = totalInterest.subtract(interestPaid);
        return remaining.max(BigDecimal.ZERO);
    }

    private long calculateDaysOverdue(LocalDate maturityDate, LocalDate today) {
        LocalDate yesterday = today.minusDays(1);
        
        if (maturityDate.isAfter(yesterday)) {
            return 0;
        }
        
        return java.time.temporal.ChronoUnit.DAYS.between(maturityDate, yesterday) + 1;
    }

    private BigDecimal getInterestRate() {
        try {
            FeeConfiguration interestFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.INTEREST_FEE);
            return interestFee.getPercentageValue();
        } catch (Exception e) {
            log.warn("Using fallback interest rate due to configuration error: {}", e.getMessage());
            return new BigDecimal("15.00"); // Fallback default
        }
    }

    private LoanAccount getLoanAccount(Long loanAppId) {
        return loanAccountRepo.findByLoanApplicationIdAndAccountType(
            loanAppId, LoanAccount.AccountType.LOAN_ACCOUNT
        ).stream().findFirst().orElseThrow(() -> new RuntimeException("Loan account not found for application: " + loanAppId));
    }

// In LoanBalanceService
public void updateBalanceAfterPenalty(Long loanAppId, BigDecimal penaltyAmount) {
    List<LoanAccount> loanAccounts = loanAccountRepo.findByLoanApplicationIdAndAccountType(
        loanAppId, LoanAccount.AccountType.LOAN_ACCOUNT);
    
    if (loanAccounts == null || loanAccounts.isEmpty()) {
        throw new RuntimeException("Loan account not found");
    }
    
    LoanAccount loanAccount = loanAccounts.get(0);
    
    // DECREASE the loan balance by penalty amount
    loanAccount.setCurrentBalance(loanAccount.getCurrentBalance().subtract(penaltyAmount));
    loanAccountRepo.save(loanAccount);
}
}