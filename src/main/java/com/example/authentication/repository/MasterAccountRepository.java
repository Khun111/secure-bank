package com.example.authentication.repository;

import com.example.authentication.model.MasterAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface MasterAccountRepository extends JpaRepository<MasterAccount, Long> {
    Optional<MasterAccount> findByAccountNumber(String accountNumber);
    List<MasterAccount> findByAccountType(MasterAccount.AccountType accountType);
}
