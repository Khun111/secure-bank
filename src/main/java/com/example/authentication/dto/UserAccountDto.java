package com.example.authentication.dto;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class UserAccountDto {
    private Long id;
    private Long userId;
    private String accountNumber;
    private BigDecimal balance = new BigDecimal("1000000000.00"); // Starting balance
}
