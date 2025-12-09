package com.example.authentication.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.model.TransactionLedger;
import com.example.authentication.repository.CommercialAccountRepository;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.repository.TransactionLedgerRepository;
import com.example.authentication.repository.LoanAccountRepository;
// UserService not required here
import com.example.authentication.util.TransactionFilterUtil;

@RestController
@RequestMapping("/api/approver")
public class ApproverDashboardController {

    @Autowired
    private TransactionLedgerRepository ledgerRepo;

    @Autowired
    private CommercialAccountRepository commercialAccountRepo;
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private LoanAccountRepository loanAccountRepo;

    // userService not required here for current endpoints

    /**
     * Get transactions relevant for approvers. Approvers may filter by userId, accountType (non-MASTER), and date range.
     */
    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getApproverTransactions(
            @RequestParam(required = false) String accountType,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            List<TransactionLedger> transactions;

            if (userId != null) {
                // Filter transactions by loans belonging to the given user (preferred over commercial account)
                List<LoanApplication> loans = loanAppRepo.findAllByUserId(userId);
                var merged = new java.util.HashMap<Long, TransactionLedger>();

                for (LoanApplication loan : loans) {
                    String loanPrefix = "LN" + loan.getId();
                    // find all ledger rows that reference this loan (loanAccountNumber contains loanPrefix)
                    List<TransactionLedger> byLoanRef = ledgerRepo.findByLoanAccountNumberContaining(loanPrefix);
                    for (TransactionLedger t : byLoanRef) merged.put(t.getId(), t);
                }

                // Also include any legacy commercial-account-based rows for backwards compatibility
                var maybeComm = commercialAccountRepo.findByUserId(userId);
                if (maybeComm.isPresent()) {
                    String commAcct = maybeComm.get().getAccountNumber();
                    List<TransactionLedger> commRows = ledgerRepo.findByInflowAccountOrDestinationAccount(commAcct, commAcct);
                    for (TransactionLedger t : commRows) merged.put(t.getId(), t);
                }

                // Also include legacy "CA<userId>" identifiers
                List<TransactionLedger> altRows = ledgerRepo.findByInflowAccountOrDestinationAccount("CA" + userId, "CA" + userId);
                for (TransactionLedger t : altRows) merged.put(t.getId(), t);

                transactions = merged.values().stream().collect(Collectors.toList());
            } else {
                transactions = ledgerRepo.findAllByOrderByTransactionDateDesc();
            }

            // Reject master account filters for approvers (they shouldn't see master aggregates)
            if (accountType != null && accountType.trim().toUpperCase().startsWith("MASTER")) {
                transactions = List.of();
            } else if (accountType != null && !accountType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByAccountType(transactions, accountType);
            }

            // Date filtering
            transactions = TransactionFilterUtil.filterTransactionsByDate(transactions, dateFrom, dateTo);

            // Entry type filter
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }

            List<Map<String, Object>> mapped = transactions.stream().map(tx -> {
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
                // placeholder for running balance
                m.put("runningBalance", null);
                return m;
            }).collect(Collectors.toList());
            // Compute running balance per loanAccountNumber group (if present)
            Map<String, List<Integer>> idxByLoan = new HashMap<>();
            for (int i = 0; i < mapped.size(); i++) {
                Object loanRef = mapped.get(i).get("loanAccountNumber");
                if (loanRef != null) {
                    String loanAcct = loanRef.toString();
                    idxByLoan.computeIfAbsent(loanAcct, k -> new java.util.ArrayList<>()).add(i);
                }
            }

            for (var entry : idxByLoan.entrySet()) {
                String loanAcct = entry.getKey();
                java.math.BigDecimal currentBalance = java.math.BigDecimal.ZERO;
                var accs = loanAccountRepo.findByLoanAccountNumber(loanAcct);
                if (!accs.isEmpty()) currentBalance = accs.get(0).getCurrentBalance();

                List<Integer> idxs = entry.getValue();
                idxs.sort((a, b) -> {
                    java.time.LocalDateTime ta = (java.time.LocalDateTime) mapped.get(a).get("transactionDate");
                    java.time.LocalDateTime tb = (java.time.LocalDateTime) mapped.get(b).get("transactionDate");
                    return tb.compareTo(ta);
                });

                java.math.BigDecimal running = currentBalance;
                for (Integer idx : idxs) {
                    Map<String, Object> txMap = mapped.get(idx);
                    txMap.put("runningBalance", running);
                    String inflow = (String) txMap.get("inflowAccount");
                    String dest = (String) txMap.get("destinationAccount");
                    java.math.BigDecimal amount = (java.math.BigDecimal) txMap.get("amount");
                    if (loanAcct.equals(dest)) {
                        running = running.subtract(amount);
                    } else if (loanAcct.equals(inflow)) {
                        running = running.add(amount);
                    }
                }
            }

            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", mapped);
            result.put("totalCount", mapped.size());
            result.put("totals", totals);

            return ResponseEntity.ok(ApiResponse.success("Approver transactions retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}


