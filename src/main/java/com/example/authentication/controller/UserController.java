package com.example.authentication.controller;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.LoginRequest;
import com.example.authentication.dto.LoginResponse;
import com.example.authentication.dto.OtpRequest;
import com.example.authentication.dto.RegisterUserRequest;
import com.example.authentication.dto.ResetPasswordRequest;
import com.example.authentication.dto.UpdateUserRequest;
import com.example.authentication.dto.UserDto;
import com.example.authentication.dto.UserSimplifiedDto;
import com.example.authentication.dto.ValidateOtpRequest;
import com.example.authentication.model.CommercialAccount;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.model.User;
import com.example.authentication.model.TransactionLedger;
import com.example.authentication.repository.CommercialAccountRepository;
import com.example.authentication.repository.TransactionLedgerRepository;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.repository.LoanAccountRepository;
import com.example.authentication.service.UserService;
import com.example.authentication.util.AuthUtil;
import com.example.authentication.util.JwtUtil;
import com.example.authentication.util.TransactionFilterUtil;


@RestController
@RequestMapping("/api/auth")
public class UserController {

    @Autowired
    private UserService userService;
    @Autowired
    private CommercialAccountRepository commercialAccountRepository;

    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private AuthUtil authUtil;
    
    @Autowired
    private TransactionLedgerRepository ledgerRepo;
    
    @Autowired
    private LoanApplicationRepository loanAppRepo;
    
    @Autowired
    private LoanAccountRepository loanAccountRepo;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserDto>> registerUser(@RequestBody RegisterUserRequest user) {
        try {
            User registeredUser = userService.registerUser(user);
            String commercialAccountNumber = commercialAccountRepository.findByUser(registeredUser)
            .map(CommercialAccount::getAccountNumber)
            .orElse("ACCOUNT_PENDING");
            
            UserDto userDto = new UserDto(registeredUser.getId(), registeredUser.getFullName(), registeredUser.getEmail(), registeredUser.getPassword(), registeredUser.getAddress(), registeredUser.getTier(), registeredUser.getRequestedTier(), registeredUser.getRole(), user.getBvn(), user.getNin(), registeredUser.isVerified(), registeredUser.isAuthorizeTier(), commercialAccountNumber);
            return ResponseEntity.ok(ApiResponse.success("User registered successfully", userDto));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Registration failed: " + e.getMessage()));
        }
    }


    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> loginUser(@RequestBody LoginRequest request) {
        try {
            LoginResponse loginResponse = userService.loginUser(request.email, request.password);
            return ResponseEntity.ok(ApiResponse.success("Login successful", loginResponse));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Login failed: " + e.getMessage()));
        }
    }

    @GetMapping("/all")
    public ResponseEntity<ApiResponse<List<UserDto>>> getAllUsers() {
        try {
            List<User> users = userService.getAllUsers();
            List<UserDto> userDtos = users.stream()
                .map(user -> new UserDto(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPassword(),
                    user.getAddress(),
                    user.getTier(),
                    user.getRequestedTier(),
                    user.getRole(),
                    user.getBvn(),
                    user.getNin(),
                    user.isVerified(),
                    user.isAuthorizeTier(),
                    null
                ))
                .collect(Collectors.toList());
            return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully", userDtos));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve users: " + e.getMessage()));
        }
    }

    @GetMapping("/")
    public ResponseEntity<ApiResponse<List<UserDto>>> getAllUsersByAuthorizeTier(@RequestParam boolean authorizeTier) {
        try {
            List<User> users = userService.getAllUsersByAuthorizeTier(authorizeTier);
            List<UserDto> userDtos = users.stream()
                .map(user -> new UserDto(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPassword(),
                    user.getAddress(),
                    user.getTier(),
                    user.getRequestedTier(),
                    user.getRole(),
                    user.getBvn(),
                    user.getNin(),
                    user.isVerified(),
                    user.isAuthorizeTier(),
                    null
                ))
                .collect(Collectors.toList());
            return ResponseEntity.ok(ApiResponse.success("Users retrieved successfully", userDtos));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve users: " + e.getMessage()));
        }
    }
    
 
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<User>> getUserProfile(@RequestParam String email) {
        try {
            User user = userService.getUserProfile(email);
            return ResponseEntity.ok(ApiResponse.success("User profile retrieved successfully", user));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve user profile: " + e.getMessage()));
        }
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserSimplifiedDto>> getUserById(@PathVariable Long userId) {
        try {
            UserSimplifiedDto user = userService.getUserById(userId);
            return ResponseEntity.ok(ApiResponse.success("User profile retrieved successfully", user));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve user profile: " + e.getMessage()));
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<String>> updateUserProfile(
        @RequestBody UpdateUserRequest user) {
        try {
                userService.updateUserProfile(user);
                return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", null));
            }
            catch (Exception e) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Update failed: " + e.getMessage()));
            }
    }

@DeleteMapping("/{userId}")
public ResponseEntity<ApiResponse<String>> deleteUser(
    @PathVariable Long userId,
    @RequestHeader("Authorization") String authHeader) {
    
    // Prevent admins from deleting themselves
    String currentUserEmail = jwtUtil.extractEmail(authHeader.replace("Bearer ", ""));
    User currentUser = userService.getUserProfile(currentUserEmail);
    
    if (currentUser.getId().equals(userId)) {
        return ResponseEntity.badRequest()
            .body(ApiResponse.error("You cannot delete your own account"));
    }
    
    userService.deleteUser(userId);
    return ResponseEntity.ok(ApiResponse.success("User deleted successfully", null));
}

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(@RequestBody ResetPasswordRequest request) {
        try {
            userService.resetPassword(request.email, request.newPassword);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Password reset failed: " + e.getMessage()));
        }
    }

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<String>> sendOtp(@RequestBody OtpRequest request) {
        try {
            userService.sendOtp(request.email);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to send OTP: " + e));
        }
    }

    @PostMapping("/validate-otp")
    public ResponseEntity<ApiResponse<String>> validateOtp(@RequestBody ValidateOtpRequest request) {
        try {
            boolean isValid = userService.validateOtp(request.email, request.otp);
            if (isValid) {
                return ResponseEntity.ok(ApiResponse.success("OTP validated successfully", "OTP is valid"));
            } else {
                return ResponseEntity.badRequest().body(ApiResponse.error("Invalid OTP"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("OTP validation failed: " + e.getMessage()));
        }
    }

    /**
     * Get transactions for the authenticated user. Frontend will handle Excel export.
     * Supports optional filtering by accountType and date range.
     */
    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserTransactions(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) String accountType,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            String token = authHeader.replace("Bearer ", "");
            String email = jwtUtil.extractEmail(token);
            User user = userService.getUserProfile(email);

            // 1) Collect ledger rows by user's loans
            var merged = new java.util.HashMap<Long, TransactionLedger>();

            List<LoanApplication> userLoans = loanAppRepo.findAllByUserId(user.getId());
            for (LoanApplication loan : userLoans) {
                String loanPrefix = "LN" + loan.getId();
                List<TransactionLedger> byLoanRef = ledgerRepo.findByLoanAccountNumberContaining(loanPrefix);
                for (TransactionLedger t : byLoanRef) merged.put(t.getId(), t);
            }

            // 2) Also include any ledger rows referencing the persisted commercial account or legacy "CA{id}" (read-only fallback)
            String commAcct = commercialAccountRepository.findByUser(user)
                    .map(CommercialAccount::getAccountNumber)
                    .orElse(null);
            if (commAcct != null) {
                List<TransactionLedger> commRows = ledgerRepo.findByInflowAccountOrDestinationAccount(commAcct, commAcct);
                for (TransactionLedger t : commRows) merged.put(t.getId(), t);
            }
            List<TransactionLedger> altRows = ledgerRepo.findByInflowAccountOrDestinationAccount("CA" + user.getId(), "CA" + user.getId());
            for (TransactionLedger t : altRows) merged.put(t.getId(), t);

            List<TransactionLedger> transactions = merged.values().stream().collect(Collectors.toList());

            // 3) Apply account type filter (if provided)
            if (accountType != null && !accountType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByAccountType(transactions, accountType);
            }

            // 4) Apply date filter
            transactions = TransactionFilterUtil.filterTransactionsByDate(transactions, dateFrom, dateTo);

            // 4b) Apply entry type filter (DEBIT/CREDIT) if provided
            if (entryType != null && !entryType.isBlank()) {
                transactions = TransactionFilterUtil.filterTransactionsByEntryType(transactions, entryType);
            }

            // 5) Map transactions for frontend and compute runningBalance per loan account where applicable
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
                m.put("runningBalance", null);
                return m;
            }).collect(Collectors.toList());

            // Compute runningBalance per loanAccountNumber (descending logic)
            Map<String, List<Integer>> idxsByLoan = new HashMap<>();
            for (int i = 0; i < mapped.size(); i++) {
                Object loanRef = mapped.get(i).get("loanAccountNumber");
                if (loanRef != null) {
                    String loanAcct = loanRef.toString();
                    idxsByLoan.computeIfAbsent(loanAcct, k -> new java.util.ArrayList<>()).add(i);
                }
            }
            for (var entry : idxsByLoan.entrySet()) {
                String loanAcct = entry.getKey();
                java.math.BigDecimal currentBalance = java.math.BigDecimal.ZERO;
                var accs = loanAccountRepo.findByLoanAccountNumber(loanAcct);
                if (!accs.isEmpty()) currentBalance = accs.get(0).getCurrentBalance();

                List<Integer> idxs = entry.getValue();
                idxs.sort((a, b) -> {
                    java.time.LocalDateTime ta = (java.time.LocalDateTime) mapped.get(a).get("transactionDate");
                    java.time.LocalDateTime tb = (java.time.LocalDateTime) mapped.get(b).get("transactionDate");
                    return tb.compareTo(ta); // descending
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

            // Compute debit/credit totals and balance check
            Map<String, Object> totals = TransactionFilterUtil.computeDebitCreditSums(transactions);

            Map<String, Object> result = new HashMap<>();
            result.put("transactions", mapped);
            result.put("totalCount", mapped.size());
            result.put("totals", totals);
            return ResponseEntity.ok(ApiResponse.success("User transactions retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve transactions: " + e.getMessage()));
        }
    }

    /**
     * Return account summaries for authenticated user's loans.
     * For each loan account (LN...), returns current balance and aggregated inflows/outflows in the date range.
     */
    @GetMapping("/accounts/summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserAccountsSummary(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo) {
        try {
            String token = authHeader.replace("Bearer ", "");
            String email = jwtUtil.extractEmail(token);
            User user = userService.getUserProfile(email);

            List<com.example.authentication.model.LoanApplication> loans = loanAppRepo.findAllByUserId(user.getId());
            List<Map<String, Object>> accountsSummary = loans.stream().flatMap(loan -> {
                String loanPrefix = "LN" + loan.getId();
                List<com.example.authentication.model.LoanAccount> accounts = loanAccountRepo.findByLoanApplicationId(loan.getId());

                return accounts.stream().map(acc -> {
                    Map<String, Object> m = new HashMap<>();
                    String acctNum = acc.getLoanAccountNumber();
                    m.put("loanApplicationId", loan.getId());
                    m.put("loanAccountNumber", acctNum);
                    m.put("accountType", acc.getAccountType());
                    m.put("currentBalance", acc.getCurrentBalance());

                    // Gather ledger rows referencing this loan and/or account
                    List<TransactionLedger> txns = ledgerRepo.findByLoanAccountNumberContaining(loanPrefix);
                    // Filter to those involving this exact account (inflow or destination)
                    List<TransactionLedger> related = txns.stream()
                        .filter(tx -> acctNum.equals(tx.getInflowAccount()) || acctNum.equals(tx.getDestinationAccount()))
                        .collect(Collectors.toList());

                    // Apply date filtering
                    related = TransactionFilterUtil.filterTransactionsByDate(related, dateFrom, dateTo);

                    // Aggregate inflows/outflows for this account
                    java.math.BigDecimal inflows = related.stream()
                        .filter(tx -> acctNum.equals(tx.getDestinationAccount()))
                        .map(TransactionLedger::getAmount)
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                    java.math.BigDecimal outflows = related.stream()
                        .filter(tx -> acctNum.equals(tx.getInflowAccount()))
                        .map(TransactionLedger::getAmount)
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

                    m.put("inflows", inflows);
                    m.put("outflows", outflows);
                    m.put("transactions", related.stream().map(tx -> {
                        Map<String, Object> t = new HashMap<>();
                        t.put("id", tx.getId());
                        t.put("particulars", tx.getParticulars());
                        t.put("inflowAccount", tx.getInflowAccount());
                        t.put("destinationAccount", tx.getDestinationAccount());
                        t.put("amount", tx.getAmount());
                        t.put("transactionDate", tx.getTransactionDate());
                        t.put("particularType", tx.getParticularType());
                        return t;
                    }).collect(Collectors.toList()));

                    return m;
                });
            }).collect(Collectors.toList());

            Map<String, Object> result = new HashMap<>();
            result.put("accounts", accountsSummary);
            result.put("totalAccounts", accountsSummary.size());

            return ResponseEntity.ok(ApiResponse.success("Accounts summary retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve accounts summary: " + e.getMessage()));
        }
    }
}