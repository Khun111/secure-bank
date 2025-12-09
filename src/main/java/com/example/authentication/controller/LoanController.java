package com.example.authentication.controller;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.RepaymentRequest;
import com.example.authentication.model.*;
import com.example.authentication.repository.*;
import com.example.authentication.service.LoanBalanceService;
import com.example.authentication.service.LoanRepaymentService;
import com.example.authentication.service.AdminConfigurationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/loans")
@Slf4j
public class LoanController {
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private LoanAccountRepository loanAccountRepo;
    
    @Autowired
    private TransactionLedgerRepository ledgerRepo;
    
    @Autowired
    private LoanBalanceService balanceService;
    
    @Autowired
    private LoanRepaymentService repaymentService;
    
    @Autowired
    private AdminConfigurationService adminConfigService;

    /**
     * Get complete loan details for frontend dashboard (all-in-one)
     */
    @GetMapping("/{loanAppId}/details")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLoanDetails(@PathVariable Long loanAppId) {
        try {
            Map<String, Object> loanDetails = new HashMap<>();
            
            // 1. Basic loan application info
            LoanApplication loanApp = loanAppRepo.findById(loanAppId)
                .orElseThrow(() -> new RuntimeException("Loan application not found"));
            loanDetails.put("loanApplication", mapLoanApplication(loanApp));
            
            // 2. All accounts created for this loan
            List<LoanAccount> accounts = loanAccountRepo.findByLoanApplicationId(loanAppId);
            loanDetails.put("accounts", accounts.stream()
                .map(this::mapLoanAccount)
                .collect(Collectors.toList()));
            
            // 3. Current balance and repayment progress
            Map<String, Object> progress = balanceService.getRepaymentProgress(loanAppId);
            loanDetails.put("repaymentProgress", progress);
            
            // 4. Detailed repayment breakdown
            Map<String, Object> breakdown = balanceService.getLoanRepaymentBreakdown(loanAppId);
            loanDetails.put("repaymentBreakdown", breakdown);
            
            // 5. Transaction history
            List<TransactionLedger> transactions = ledgerRepo.findByLoanAccountNumberContaining("LN" + loanAppId + "_");
            loanDetails.put("transactions", transactions.stream()
                .map(this::mapTransaction)
                .collect(Collectors.toList()));
            
            // 6. Repayment history (only actual repayments)
            List<Map<String, Object>> repaymentHistory = balanceService.getActualRepaymentHistory(loanAppId);
            loanDetails.put("repaymentHistory", repaymentHistory);
            
            // 7. Penalty summary
            Map<String, Object> penaltySummary = getPenaltySummary(loanAppId);
            loanDetails.put("penaltySummary", penaltySummary);
            
            // 8. Fee and interest breakdown
            Map<String, Object> feeBreakdown = getFeeAndInterestBreakdown(loanApp);
            loanDetails.put("feeBreakdown", feeBreakdown);
            
            return ResponseEntity.ok(ApiResponse.success("Loan details retrieved successfully", loanDetails));
            
        } catch (Exception e) {
            log.error("Error retrieving loan details for {}: {}", loanAppId, e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve loan details: " + e.getMessage()));
        }
    }

    /**
     * Get loan balance and repayment info only
     */
    @GetMapping("/{loanAppId}/balance")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLoanBalance(@PathVariable Long loanAppId) {
        try {
            Map<String, Object> progress = balanceService.getRepaymentProgress(loanAppId);
            Map<String, Object> breakdown = balanceService.getLoanRepaymentBreakdown(loanAppId);
            
            Map<String, Object> balanceInfo = new HashMap<>();
            balanceInfo.put("progress", progress);
            balanceInfo.put("breakdown", breakdown);
            
            return ResponseEntity.ok(ApiResponse.success("Balance information retrieved", balanceInfo));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get loan accounts only
     */
    @GetMapping("/{loanAppId}/accounts")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getLoanAccounts(@PathVariable Long loanAppId) {
        try {
            List<LoanAccount> accounts = loanAccountRepo.findByLoanApplicationId(loanAppId);
            List<Map<String, Object>> accountDetails = accounts.stream()
                .map(this::mapLoanAccount)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(ApiResponse.success("Loan accounts retrieved", accountDetails));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get transaction history for a loan
     */
    @GetMapping("/{loanAppId}/transactions")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getLoanTransactions(@PathVariable Long loanAppId) {
        try {
            List<TransactionLedger> transactions = ledgerRepo.findByLoanAccountNumberContaining("LN" + loanAppId + "_");
            List<Map<String, Object>> transactionDetails = transactions.stream()
                .map(this::mapTransaction)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(ApiResponse.success("Transactions retrieved", transactionDetails));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get penalty details
     */
    @GetMapping("/{loanAppId}/penalties")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLoanPenalties(@PathVariable Long loanAppId) {
        try {
            Map<String, Object> penaltySummary = getPenaltySummary(loanAppId);
            return ResponseEntity.ok(ApiResponse.success("Penalty details retrieved", penaltySummary));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get detailed fee and interest breakdown
     */
    @GetMapping("/{loanAppId}/fee-breakdown")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFeeBreakdown(@PathVariable Long loanAppId) {
        try {
            LoanApplication loanApp = loanAppRepo.findById(loanAppId)
                .orElseThrow(() -> new RuntimeException("Loan application not found"));
            
            Map<String, Object> feeBreakdown = getFeeAndInterestBreakdown(loanApp);
            return ResponseEntity.ok(ApiResponse.success("Fee breakdown retrieved", feeBreakdown));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Process manual repayment
     */
    @PostMapping("/{loanAppId}/repay")
    public ResponseEntity<ApiResponse<String>> processManualRepayment(
            @PathVariable Long loanAppId,
            @RequestBody RepaymentRequest request) {
        
        try {
            repaymentService.processManualRepayment(loanAppId, request.getAmount());
            return ResponseEntity.ok(ApiResponse.success("Repayment processed successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    // Helper methods

    private Map<String, Object> mapLoanApplication(LoanApplication loanApp) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", loanApp.getId());
        mapped.put("loanType", loanApp.getLoanType());
        mapped.put("amount", loanApp.getAmount());
        mapped.put("principalAmount", loanApp.getPrincipalAmount());
        mapped.put("startDate", loanApp.getStartDate());
        mapped.put("maturityDate", loanApp.getMaturityDate());
        mapped.put("durationMonths", loanApp.getDurationMonths());
        mapped.put("approvalStatus", loanApp.getApprovalStatus());
        mapped.put("applicantName", loanApp.getApplicantName());
        mapped.put("applicantEmail", loanApp.getApplicantEmail());
        mapped.put("businessName", loanApp.getBusinessName());
        mapped.put("createdAt", loanApp.getCreatedAt());
        return mapped;
    }

    private Map<String, Object> mapLoanAccount(LoanAccount account) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", account.getId());
        mapped.put("accountNumber", account.getLoanAccountNumber());
        mapped.put("accountType", account.getAccountType());
        mapped.put("totalAmount", account.getTotalLoanAmount());
        mapped.put("currentBalance", account.getCurrentBalance());
        mapped.put("principalAmount", account.getPrincipalAmount());
        mapped.put("interestRate", account.getInterestRate());
        mapped.put("status", account.getStatus());
        mapped.put("approvalNames", account.getApprovalNames());
        mapped.put("createdAt", account.getCreatedAt());
        return mapped;
    }

    private Map<String, Object> mapTransaction(TransactionLedger transaction) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", transaction.getId());
        mapped.put("particulars", transaction.getParticulars());
        mapped.put("inflowAccount", transaction.getInflowAccount());
        mapped.put("destinationAccount", transaction.getDestinationAccount());
        mapped.put("particularType", transaction.getParticularType());
        mapped.put("accountName", transaction.getAccountName());
        mapped.put("amount", transaction.getAmount());
        mapped.put("transactionDate", transaction.getTransactionDate());
        mapped.put("loanAccountNumber", transaction.getLoanAccountNumber());
        return mapped;
    }

    private Map<String, Object> getPenaltySummary(Long loanAppId) {
        Map<String, Object> penaltySummary = new HashMap<>();
        
        try {
            List<TransactionLedger> penaltyTransactions = ledgerRepo.findByLoanAccountNumberAndParticularsContaining(
                "LN" + loanAppId + "_LOAN", "Penalty"
            );

            // The actual amount deducted from the loan account is represented by the DEBIT entries
            // where the loan account is the inflowAccount (money leaving the loan account).
            BigDecimal totalPenalties = penaltyTransactions.stream()
                .filter(txn -> "D".equals(txn.getParticularType()) && ("LN" + loanAppId + "_LOAN").equals(txn.getInflowAccount()))
                .map(TransactionLedger::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

            penaltySummary.put("totalPenalties", totalPenalties);
            // Still include all penalty-related transactions for audit (both D and C)
            penaltySummary.put("penaltyTransactions", penaltyTransactions.stream()
                .map(this::mapTransaction)
                .collect(Collectors.toList()));
            
            LoanApplication loanApp = loanAppRepo.findById(loanAppId).orElse(null);
            if (loanApp != null && loanApp.getMaturityDate().isBefore(LocalDate.now())) {
                long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(
                    loanApp.getMaturityDate(), LocalDate.now());
                penaltySummary.put("isOverdue", true);
                penaltySummary.put("daysOverdue", daysOverdue);
                
                BigDecimal currentBalance = balanceService.getCurrentBalance(loanAppId);
                BigDecimal dailyPenaltyRate = adminConfigService.getFeeConfiguration(com.example.authentication.model.FeeConfiguration.FeeType.PENALTY_FEE)
                        .getPercentageValue()
                        .divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP);
                BigDecimal estimatedDailyPenalty = currentBalance.multiply(dailyPenaltyRate);
                penaltySummary.put("estimatedDailyPenalty", estimatedDailyPenalty);
            } else {
                penaltySummary.put("isOverdue", false);
                penaltySummary.put("daysOverdue", 0);
            }
            
        } catch (Exception e) {
            log.warn("Error calculating penalty summary for loan {}: {}", loanAppId, e.getMessage());
        }
        
        return penaltySummary;
    }

    /**
 * Calculate fee and interest breakdown
 */
    private Map<String, Object> getFeeAndInterestBreakdown(LoanApplication loanApp) {
        Map<String, Object> breakdown = new HashMap<>();
        BigDecimal totalAmount = loanApp.getAmount();
        
        try {
            // Get fee configurations
            BigDecimal managementFeePercent = getManagementFeePercent();
            BigDecimal insuranceFeePercent = getInsuranceFeePercent();
            BigDecimal interestRate = getInterestRate();
            
            // Calculate fees (these are costs to the borrower, not reducing principal)
            BigDecimal managementFee = totalAmount.multiply(managementFeePercent.divide(new BigDecimal("100")));
            BigDecimal insuranceFee = totalAmount.multiply(insuranceFeePercent.divide(new BigDecimal("100")));
            BigDecimal searchFee = BigDecimal.ZERO;
            
            if (loanApp.getLoanType() == LoanApplication.LoanType.BUSINESS) {
                searchFee = new BigDecimal("10000.00");
            }
            
            BigDecimal totalFees = managementFee.add(insuranceFee).add(searchFee);
            BigDecimal netDisbursement = totalAmount.subtract(totalFees);
            
            // Calculate total interest over loan term - USE FULL PRINCIPAL
            Integer durationMonths = loanApp.getDurationMonths() != null ? loanApp.getDurationMonths() : 12;
            
            // Use 15% as MONTHLY interest rate (not annual)
            BigDecimal monthlyInterestRate = interestRate.divide(new BigDecimal("100")); // 0.15 for 15%
            
            // Calculate monthly interest on FULL principal
            BigDecimal monthlyInterest = totalAmount.multiply(monthlyInterestRate);
            
            // Calculate monthly principal payment
            BigDecimal monthlyPrincipal = totalAmount.divide(new BigDecimal(durationMonths), 2, RoundingMode.HALF_UP);
            
            // Total monthly payment = principal + interest
            BigDecimal monthlyPayment = monthlyPrincipal.add(monthlyInterest);
            
            // Total repayment = full principal + total interest
            BigDecimal totalInterest = monthlyInterest.multiply(new BigDecimal(durationMonths));
            BigDecimal totalRepayment = totalAmount.add(totalInterest);
            
            // Build breakdown
            breakdown.put("loanAmount", totalAmount);
            breakdown.put("managementFee", managementFee);
            breakdown.put("managementFeePercent", managementFeePercent);
            breakdown.put("insuranceFee", insuranceFee);
            breakdown.put("insuranceFeePercent", insuranceFeePercent);
            breakdown.put("searchFee", searchFee);
            breakdown.put("totalFees", totalFees);
            breakdown.put("netDisbursement", netDisbursement);
            breakdown.put("interestRate", interestRate);
            breakdown.put("interestRateType", "MONTHLY"); // Clarify this is monthly rate
            breakdown.put("loanTermMonths", durationMonths);
            breakdown.put("monthlyPayment", monthlyPayment);
            breakdown.put("monthlyPrincipal", monthlyPrincipal);
            breakdown.put("monthlyInterest", monthlyInterest);
            breakdown.put("totalRepayment", totalRepayment);
            breakdown.put("totalInterest", totalInterest);
            
            // Fee transactions from ledger
            List<Map<String, Object>> feeTransactions = getFeeTransactions(loanApp.getId());
            breakdown.put("feeTransactions", feeTransactions);
            
        } catch (Exception e) {
            log.warn("Error calculating fee breakdown for loan {}: {}", loanApp.getId(), e.getMessage());
            breakdown.put("error", "Unable to calculate fee breakdown");
        }
        
        return breakdown;
    }
        /**
     * Get actual fee transactions from ledger
     */
    private List<Map<String, Object>> getFeeTransactions(Long loanAppId) {
        try {
            List<TransactionLedger> allTransactions = ledgerRepo.findByLoanAccountNumberContaining("LN" + loanAppId + "_");
            
            return allTransactions.stream()
                .filter(txn -> txn.getParticulars().contains("Fee") || 
                              txn.getParticulars().contains("Management") || 
                              txn.getParticulars().contains("Insurance") || 
                              txn.getParticulars().contains("Search"))
                .map(txn -> {
                    Map<String, Object> feeTxn = new HashMap<>();
                    feeTxn.put("description", txn.getParticulars());
                    feeTxn.put("amount", txn.getAmount());
                    feeTxn.put("date", txn.getTransactionDate());
                    feeTxn.put("type", txn.getParticularType());
                    return feeTxn;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Error retrieving fee transactions for loan {}: {}", loanAppId, e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Calculate monthly payment using amortization formula
     */
    private BigDecimal calculateMonthlyPayment(BigDecimal principal, BigDecimal annualRate, Integer months) {
        try {
            BigDecimal monthlyRate = annualRate.divide(new BigDecimal("1200"), 10, RoundingMode.HALF_UP);
            BigDecimal onePlusRate = BigDecimal.ONE.add(monthlyRate);
            BigDecimal numerator = monthlyRate.multiply(onePlusRate.pow(months));
            BigDecimal denominator = onePlusRate.pow(months).subtract(BigDecimal.ONE);
            
            return principal.multiply(numerator).divide(denominator, 2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.warn("Error calculating monthly payment: {}", e.getMessage());
            // Fallback: simple calculation
            BigDecimal monthlyInterest = principal.multiply(annualRate.divide(new BigDecimal("1200")));
            return principal.divide(new BigDecimal(months), 2, RoundingMode.HALF_UP).add(monthlyInterest);
        }
    }

    /**
     * Calculate APR (simplified)
     */
    private BigDecimal calculateAPR(BigDecimal loanAmount, BigDecimal totalRepayment, Integer months) {
        try {
            BigDecimal totalInterest = totalRepayment.subtract(loanAmount);
            BigDecimal monthlyInterest = totalInterest.divide(new BigDecimal(months), 10, RoundingMode.HALF_UP);
            BigDecimal annualInterest = monthlyInterest.multiply(new BigDecimal("12"));
            
            return annualInterest.divide(loanAmount, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
        } catch (Exception e) {
            log.warn("Error calculating APR: {}", e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /**
     * Get fee rates from configuration (hardcoded for now)
     */
    private BigDecimal getManagementFeePercent() {
        return new BigDecimal("1.00"); // 1% default
    }

    private BigDecimal getInsuranceFeePercent() {
        return new BigDecimal("1.00"); // 1% default
    }

    private BigDecimal getInterestRate() {
        return new BigDecimal("15.00"); // 15% default
    }
}