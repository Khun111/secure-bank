package com.example.authentication.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.model.LoanAccount;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.model.MasterAccount;
import com.example.authentication.model.TransactionLedger;
import com.example.authentication.repository.CommercialAccountRepository;
import com.example.authentication.repository.LoanAccountRepository;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.repository.MasterAccountRepository;
import com.example.authentication.repository.TransactionLedgerRepository;
import com.example.authentication.util.TransactionFilterUtil;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/admin")
@Slf4j
public class AdminDashboardController {
    
    @Autowired
    private MasterAccountRepository masterAccountRepo;
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private LoanAccountRepository loanAccountRepo;
    
    @Autowired
    private TransactionLedgerRepository ledgerRepo;
    
    @Autowired
    private CommercialAccountRepository commercialAccountRepo;

    /**
     * Get complete admin dashboard overview
     */
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminDashboard() {
        try {
            Map<String, Object> dashboard = new HashMap<>();
            
            // 1. Master accounts overview
            dashboard.put("masterAccounts", getMasterAccountsOverview());
            
            // 2. Loan portfolio summary
            dashboard.put("loanPortfolio", getLoanPortfolioSummary());
            
            // 3. Recent transactions across all accounts
            dashboard.put("recentTransactions", getRecentTransactions());
            
            // 4. System health and totals
            dashboard.put("systemOverview", getSystemOverview());
            
            return ResponseEntity.ok(ApiResponse.success("Admin dashboard retrieved", dashboard));
            
        } catch (Exception e) {
            log.error("Error retrieving admin dashboard: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve admin dashboard"));
        }
    }

    /**
     * Get detailed master accounts with balances and movements
     */
    @GetMapping("/master-accounts")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMasterAccounts() {
        try {
            List<MasterAccount> masterAccounts = masterAccountRepo.findAll();
            List<Map<String, Object>> accountDetails = masterAccounts.stream()
                .map(this::mapMasterAccountWithDetails)
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(ApiResponse.success("Master accounts retrieved", accountDetails));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get all fund movements with filtering
     */
    @GetMapping("/fund-movements")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFundMovements(
            @RequestParam(required = false) String accountType,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        
        try {
            List<TransactionLedger> transactions;
            
            if (accountType != null && !accountType.isEmpty()) {
                // Filter by account type (MASTER, LOAN, COMMERCIAL, etc.)
                transactions = getTransactionsByAccountType(accountType);
            } else {
                // Get all transactions
                transactions = ledgerRepo.findAllByOrderByTransactionDateDesc();
            }
            
            // Apply date filtering if provided
            if (dateFrom != null || dateTo != null) {
                transactions = filterTransactionsByDate(transactions, dateFrom, dateTo);
            }

            // Apply entryType filter if provided (D/C or DEBIT/CREDIT)
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }
            
            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", transactions.stream()
                .map(this::mapTransactionWithDetails)
                .collect(Collectors.toList()));
            result.put("totalCount", transactions.size());
            result.put("totals", totals);
            
            return ResponseEntity.ok(ApiResponse.success("Fund movements retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Admin-only: Get master account transactions with filtering by master account type and optionally by user.
     */
    @GetMapping("/master-transactions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMasterAccountTransactions(
            @RequestParam(required = false) String masterAccountType,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            List<TransactionLedger> transactions = ledgerRepo.findAllByOrderByTransactionDateDesc();

            // Filter by master account type (supports MASTER_* enum values)
            if (masterAccountType != null && !masterAccountType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByAccountType(transactions, masterAccountType);
            }

            // Filter by user if provided - prefer loan-account-based filtering to capture all loan movements
            if (userId != null) {
                java.util.Map<Long, TransactionLedger> merged = new java.util.HashMap<>();
                // Include ledger rows that reference any loan of the user
                var userLoans = loanAppRepo.findAllByUserId(userId);
                for (var loan : userLoans) {
                    String loanPrefix = "LN" + loan.getId();
                    List<TransactionLedger> byLoanRef = ledgerRepo.findByLoanAccountNumberContaining(loanPrefix);
                    for (TransactionLedger t : byLoanRef) merged.put(t.getId(), t);
                }

                // Also include legacy commercial account rows if they exist
                var maybeComm = commercialAccountRepo.findByUserId(userId);
                if (maybeComm.isPresent()) {
                    String commAcct = maybeComm.get().getAccountNumber();
                    List<TransactionLedger> commRows = ledgerRepo.findByInflowAccountOrDestinationAccount(commAcct, commAcct);
                    for (TransactionLedger t : commRows) merged.put(t.getId(), t);
                }

                // legacy "CA<userId>" rows
                List<TransactionLedger> altRows = ledgerRepo.findByInflowAccountOrDestinationAccount("CA" + userId, "CA" + userId);
                for (TransactionLedger t : altRows) merged.put(t.getId(), t);

                // Intersect with current transactions list to preserve any accountType/master filters applied earlier
                var filtered = transactions.stream()
                    .filter(tx -> merged.containsKey(tx.getId()))
                    .collect(Collectors.toList());

                transactions = filtered;
            }

            // Date filtering
            transactions = TransactionFilterUtil.filterTransactionsByDate(transactions, dateFrom, dateTo);

            // Entry type filter
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }

            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", transactions.stream()
                .map(this::mapTransactionWithDetails)
                .collect(Collectors.toList()));
            result.put("totalCount", transactions.size());
            result.put("totals", totals);

            return ResponseEntity.ok(ApiResponse.success("Master account transactions retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Admin: Get ledger for a specific account (master or loan account) with running balance per transaction.
     * Returns transactions involving the account and a runningBalance field (balance after that transaction).
     */
    @GetMapping("/account/{accountNumber}/ledger")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAccountLedger(
            @PathVariable String accountNumber,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            // Get all transactions involving this account
            List<TransactionLedger> transactions = ledgerRepo.findByInflowAccountOrDestinationAccount(accountNumber, accountNumber);

            // Apply date filtering
            transactions = TransactionFilterUtil.filterTransactionsByDate(transactions, dateFrom, dateTo);

            // Apply entry type filter
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }

            // Sort by transactionDate descending
            transactions.sort((a, b) -> b.getTransactionDate().compareTo(a.getTransactionDate()));

            // Determine starting balance for running computation
            java.math.BigDecimal currentBalance = java.math.BigDecimal.ZERO;
            var maybeMaster = masterAccountRepo.findByAccountNumber(accountNumber);
            if (maybeMaster.isPresent()) {
                currentBalance = maybeMaster.get().getBalance();
            } else {
                // try loan account
                var loanAccs = loanAccountRepo.findByLoanAccountNumber(accountNumber);
                if (!loanAccs.isEmpty()) currentBalance = loanAccs.get(0).getCurrentBalance();
            }

            List<Map<String, Object>> mapped = new java.util.ArrayList<>();
            java.math.BigDecimal running = currentBalance;
            for (TransactionLedger tx : transactions) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", tx.getId());
                m.put("particulars", tx.getParticulars());
                m.put("inflowAccount", tx.getInflowAccount());
                m.put("destinationAccount", tx.getDestinationAccount());
                m.put("particularType", tx.getParticularType());
                m.put("accountName", tx.getAccountName());
                m.put("amount", tx.getAmount());
                m.put("transactionDate", tx.getTransactionDate());
                m.put("loanAccountNumber", tx.getLoanAccountNumber());
                m.put("inflowAccountType", TransactionFilterUtil.classifyAccountType(tx.getInflowAccount()));
                m.put("destinationAccountType", TransactionFilterUtil.classifyAccountType(tx.getDestinationAccount()));

                m.put("runningBalance", running);

                // adjust running for prior transaction
                if (accountNumber.equals(tx.getDestinationAccount())) {
                    running = running.subtract(tx.getAmount());
                } else if (accountNumber.equals(tx.getInflowAccount())) {
                    running = running.add(tx.getAmount());
                }

                mapped.add(m);
            }

            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", mapped);
            result.put("totalCount", mapped.size());
            result.put("totals", totals);

            return ResponseEntity.ok(ApiResponse.success("Account ledger retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Admin: Get chronological ledger for a specific account (ascending by date) with running balance per transaction.
     * Useful for audit views where the running balance should be shown forward in time.
     */
    @GetMapping("/account/{accountNumber}/ledger/chronological")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAccountLedgerChronological(
            @PathVariable String accountNumber,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            // Get all transactions involving this account
            List<TransactionLedger> transactions = ledgerRepo.findByInflowAccountOrDestinationAccount(accountNumber, accountNumber);

            // Apply date filtering
            transactions = TransactionFilterUtil.filterTransactionsByDate(transactions, dateFrom, dateTo);

            // Apply entry type filter
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }

            // Sort by transactionDate ascending
            transactions.sort((a, b) -> a.getTransactionDate().compareTo(b.getTransactionDate()));

            // Determine current balance to compute opening balance
            java.math.BigDecimal currentBalance = java.math.BigDecimal.ZERO;
            var maybeMaster = masterAccountRepo.findByAccountNumber(accountNumber);
            if (maybeMaster.isPresent()) {
                currentBalance = maybeMaster.get().getBalance();
            } else {
                var loanAccs = loanAccountRepo.findByLoanAccountNumber(accountNumber);
                if (!loanAccs.isEmpty()) currentBalance = loanAccs.get(0).getCurrentBalance();
            }

            // Compute net change of the included transactions (dest => +amount, inflow => -amount)
            java.math.BigDecimal netChange = transactions.stream()
                .map(tx -> {
                    if (accountNumber.equals(tx.getDestinationAccount())) return tx.getAmount();
                    if (accountNumber.equals(tx.getInflowAccount())) return tx.getAmount().negate();
                    return java.math.BigDecimal.ZERO;
                })
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

            // Opening balance is currentBalance - netChange
            java.math.BigDecimal running = currentBalance.subtract(netChange);

            List<Map<String, Object>> mapped = new java.util.ArrayList<>();
            for (TransactionLedger tx : transactions) {
                // apply transaction to running (ascending)
                if (accountNumber.equals(tx.getDestinationAccount())) {
                    running = running.add(tx.getAmount());
                } else if (accountNumber.equals(tx.getInflowAccount())) {
                    running = running.subtract(tx.getAmount());
                }

                Map<String, Object> m = new HashMap<>();
                m.put("id", tx.getId());
                m.put("particulars", tx.getParticulars());
                m.put("inflowAccount", tx.getInflowAccount());
                m.put("destinationAccount", tx.getDestinationAccount());
                m.put("particularType", tx.getParticularType());
                m.put("accountName", tx.getAccountName());
                m.put("amount", tx.getAmount());
                m.put("transactionDate", tx.getTransactionDate());
                m.put("loanAccountNumber", tx.getLoanAccountNumber());
                m.put("inflowAccountType", TransactionFilterUtil.classifyAccountType(tx.getInflowAccount()));
                m.put("destinationAccountType", TransactionFilterUtil.classifyAccountType(tx.getDestinationAccount()));
                m.put("runningBalance", running);
                mapped.add(m);
            }

            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", mapped);
            result.put("totalCount", mapped.size());
            result.put("totals", totals);

            return ResponseEntity.ok(ApiResponse.success("Account chronological ledger retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * Get detailed loan portfolio
     */
    @GetMapping("/loan-portfolio")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLoanPortfolio() {
        try {
            Map<String, Object> portfolio = new HashMap<>();
            
            // Total loans by status
            List<LoanApplication> allLoans = loanAppRepo.findAll();
            portfolio.put("totalLoans", allLoans.size());
            portfolio.put("loansByStatus", getLoansByStatus(allLoans));
            portfolio.put("loansByType", getLoansByType(allLoans));
            
            // Active loans with details
            List<LoanApplication> activeLoans = allLoans.stream()
                .filter(loan -> loan.getApprovalStatus() == LoanApplication.LoanApprovalStatus.APPROVED)
                .collect(Collectors.toList());
            
            portfolio.put("activeLoans", activeLoans.stream()
                .map(this::mapLoanWithFinancials)
                .collect(Collectors.toList()));
            
            // Financial totals
            portfolio.put("financialTotals", calculateFinancialTotals(activeLoans));
            
            return ResponseEntity.ok(ApiResponse.success("Loan portfolio retrieved", portfolio));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    // Helper Methods

    private Map<String, Object> getMasterAccountsOverview() {
        List<MasterAccount> accounts = masterAccountRepo.findAll();
        
        Map<String, Object> overview = new HashMap<>();
        overview.put("accounts", accounts.stream()
            .map(this::mapMasterAccount)
            .collect(Collectors.toList()));
        
        // Calculate totals
        BigDecimal totalBalance = accounts.stream()
            .map(MasterAccount::getBalance)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        overview.put("totalBalance", totalBalance);
        
        return overview;
    }

    private Map<String, Object> mapMasterAccount(MasterAccount account) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", account.getId());
        mapped.put("accountNumber", account.getAccountNumber());
        mapped.put("accountName", account.getAccountName());
        mapped.put("accountType", account.getAccountType());
        mapped.put("balance", account.getBalance());
        mapped.put("createdAt", account.getCreatedAt());
        return mapped;
    }

    private Map<String, Object> mapMasterAccountWithDetails(MasterAccount account) {
        Map<String, Object> mapped = mapMasterAccount(account);
        
        // Add transaction history for this account
        List<TransactionLedger> accountTransactions = ledgerRepo.findByInflowAccountOrDestinationAccount(
            account.getAccountNumber(), account.getAccountNumber());
        
        mapped.put("recentTransactions", accountTransactions.stream()
            .limit(10) // Last 10 transactions
            .map(this::mapTransactionWithDetails)
            .collect(Collectors.toList()));
        
        mapped.put("totalTransactions", accountTransactions.size());
        
        // Calculate inflows and outflows
        BigDecimal totalInflows = accountTransactions.stream()
            .filter(txn -> txn.getDestinationAccount().equals(account.getAccountNumber()))
            .map(TransactionLedger::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalOutflows = accountTransactions.stream()
            .filter(txn -> txn.getInflowAccount().equals(account.getAccountNumber()))
            .map(TransactionLedger::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        mapped.put("totalInflows", totalInflows);
        mapped.put("totalOutflows", totalOutflows);
        
        return mapped;
    }

    private Map<String, Object> mapTransactionWithDetails(TransactionLedger transaction) {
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
        
        // Add account type classification
        mapped.put("inflowAccountType", classifyAccountType(transaction.getInflowAccount()));
        mapped.put("destinationAccountType", classifyAccountType(transaction.getDestinationAccount()));
        
        return mapped;
    }

    private String classifyAccountType(String accountNumber) {
        if (accountNumber.startsWith("ML") || accountNumber.startsWith("MP") || 
            accountNumber.startsWith("MM") || accountNumber.startsWith("MI") || 
            accountNumber.startsWith("MINT")) {
            return "MASTER";
        } else if (accountNumber.startsWith("LN")) {
            return "LOAN";
        } else if (accountNumber.startsWith("COMMERCIAL") || accountNumber.startsWith("CA")) {
            return "COMMERCIAL";
        } else if (accountNumber.startsWith("CUSTOMER")) {
            return "CUSTOMER";
        } else {
            return "OTHER";
        }
    }

    private Map<String, Object> getLoanPortfolioSummary() {
        List<LoanApplication> allLoans = loanAppRepo.findAll();
        
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalLoans", allLoans.size());
        
        // Status breakdown
        long approvedLoans = allLoans.stream()
            .filter(loan -> loan.getApprovalStatus() == LoanApplication.LoanApprovalStatus.APPROVED)
            .count();
        long pendingLoans = allLoans.stream()
            .filter(loan -> loan.getApprovalStatus() != LoanApplication.LoanApprovalStatus.APPROVED && 
                           loan.getApprovalStatus() != LoanApplication.LoanApprovalStatus.REJECTED)
            .count();
        long rejectedLoans = allLoans.stream()
            .filter(loan -> loan.getApprovalStatus() == LoanApplication.LoanApprovalStatus.REJECTED)
            .count();
        
        summary.put("approvedLoans", approvedLoans);
        summary.put("pendingLoans", pendingLoans);
        summary.put("rejectedLoans", rejectedLoans);
        
        // Amount totals
        BigDecimal totalDisbursed = allLoans.stream()
            .filter(loan -> loan.getApprovalStatus() == LoanApplication.LoanApprovalStatus.APPROVED)
            .map(LoanApplication::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        summary.put("totalDisbursed", totalDisbursed);
        
        return summary;
    }

    private List<TransactionLedger> getRecentTransactions() {
        return ledgerRepo.findTop50ByOrderByTransactionDateDesc();
    }

    private Map<String, Object> getSystemOverview() {
        Map<String, Object> overview = new HashMap<>();
        
        // Total counts
        overview.put("totalMasterAccounts", masterAccountRepo.count());
        overview.put("totalLoanApplications", loanAppRepo.count());
        overview.put("totalCommercialAccounts", commercialAccountRepo.count());
        overview.put("totalTransactions", ledgerRepo.count());
        
        // Current date
        overview.put("lastUpdated", LocalDateTime.now());
        
        return overview;
    }

    private List<TransactionLedger> getTransactionsByAccountType(String accountType) {
        switch (accountType.toUpperCase()) {
            case "MASTER":
                return ledgerRepo.findByInflowAccountStartingWithOrDestinationAccountStartingWith("M", "M");
            case "LOAN":
                return ledgerRepo.findByInflowAccountStartingWithOrDestinationAccountStartingWith("LN", "LN");
            case "COMMERCIAL":
                return ledgerRepo.findByInflowAccountStartingWithOrDestinationAccountStartingWith("COMMERCIAL", "COMMERCIAL");
            default:
                return ledgerRepo.findAllByOrderByTransactionDateDesc();
        }
    }

    private List<TransactionLedger> filterTransactionsByDate(List<TransactionLedger> transactions, String dateFrom, String dateTo) {
        // Implement date filtering logic here
        return transactions; // Simplified - implement proper date filtering
    }

    private Map<String, Long> getLoansByStatus(List<LoanApplication> loans) {
        return loans.stream()
            .collect(Collectors.groupingBy(
                loan -> loan.getApprovalStatus().name(),
                Collectors.counting()
            ));
    }

    private Map<String, Long> getLoansByType(List<LoanApplication> loans) {
        return loans.stream()
            .collect(Collectors.groupingBy(
                loan -> loan.getLoanType().name(),
                Collectors.counting()
            ));
    }

    private Map<String, Object> mapLoanWithFinancials(LoanApplication loan) {
        Map<String, Object> mapped = new HashMap<>();
        mapped.put("id", loan.getId());
        mapped.put("applicantName", loan.getApplicantName());
        mapped.put("loanType", loan.getLoanType());
        mapped.put("amount", loan.getAmount());
        mapped.put("startDate", loan.getStartDate());
        mapped.put("maturityDate", loan.getMaturityDate());
        mapped.put("status", loan.getApprovalStatus());
        
        // Add financial details
        try {
            List<LoanAccount> accounts = loanAccountRepo.findByLoanApplicationId(loan.getId());
            Optional<LoanAccount> mainAccount = accounts.stream()
                .filter(acc -> acc.getAccountType() == LoanAccount.AccountType.LOAN_ACCOUNT)
                .findFirst();
            
            if (mainAccount.isPresent()) {
                mapped.put("currentBalance", mainAccount.get().getCurrentBalance());
                mapped.put("accountStatus", mainAccount.get().getStatus());
            }
        } catch (Exception e) {
            log.warn("Error getting financial details for loan {}: {}", loan.getId(), e.getMessage());
        }
        
        return mapped;
    }

    private Map<String, Object> calculateFinancialTotals(List<LoanApplication> activeLoans) {
        Map<String, Object> totals = new HashMap<>();
        
        BigDecimal totalPrincipal = activeLoans.stream()
            .map(LoanApplication::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        totals.put("totalPrincipal", totalPrincipal);
        totals.put("activeLoansCount", activeLoans.size());
        totals.put("averageLoanSize", totalPrincipal.divide(
            new BigDecimal(activeLoans.size() > 0 ? activeLoans.size() : 1), 2, RoundingMode.HALF_UP));
        
        return totals;
    }
}
