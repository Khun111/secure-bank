package com.example.authentication.repository;

import com.example.authentication.model.CommercialAccount;
import com.example.authentication.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CommercialAccountRepository extends JpaRepository<CommercialAccount, Long> {
    Optional<CommercialAccount> findByUser(User user);
    Optional<CommercialAccount> findByAccountNumber(String accountNumber);
    Optional<CommercialAccount> findByUserId(Long userId);
}
