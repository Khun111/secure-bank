package com.example.authentication.service;

import com.example.authentication.model.CommercialAccount;
import com.example.authentication.model.User;
import com.example.authentication.repository.CommercialAccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
@Transactional
public class CommercialAccountService {
    
    @Autowired
    private CommercialAccountRepository commercialAccountRepo;

    public CommercialAccount getOrCreateCommercialAccount(User user) {
        // Only create commercial accounts for USER role
        if (user.getRole() != User.Role.USER) {
            return null; // Approvers and Admins don't have commercial accounts
        }
        
        return commercialAccountRepo.findByUser(user)
            .orElseGet(() -> createCommercialAccount(user));
    }

    private CommercialAccount createCommercialAccount(User user) {
        // Double-check role before creating account
        if (user.getRole() != User.Role.USER) {
            return null;
        }
        
        CommercialAccount account = new CommercialAccount();
        account.setAccountNumber("CA" + System.currentTimeMillis()); // Generate unique account number
        account.setUser(user);
        account.setBalance(BigDecimal.ZERO);
        return commercialAccountRepo.save(account);
    }

    public void creditAccount(Long userId, BigDecimal amount) {
        CommercialAccount account = commercialAccountRepo.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Commercial account not found for user: " + userId));
        
        account.setBalance(account.getBalance().add(amount));
        commercialAccountRepo.save(account);
    }

    public void debitAccount(Long userId, BigDecimal amount) {
        CommercialAccount account = commercialAccountRepo.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Commercial account not found for user: " + userId));
        
        if (account.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient funds in commercial account");
        }
        
        account.setBalance(account.getBalance().subtract(amount));
        commercialAccountRepo.save(account);
    }

    public BigDecimal getBalance(Long userId) {
        CommercialAccount account = commercialAccountRepo.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Commercial account not found for user: " + userId));
        return account.getBalance();
    }

    /**
     * Safe method to get account number - returns null if user doesn't have commercial account
     */
    public String getAccountNumberSafe(User user) {
        if (user.getRole() != User.Role.USER) {
            return null;
        }
        
        CommercialAccount account = commercialAccountRepo.findByUser(user).orElse(null);
        return account != null ? account.getAccountNumber() : null;
    }
}
