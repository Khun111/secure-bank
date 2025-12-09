package com.example.authentication.dto;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class RepaymentRequest {
    private BigDecimal amount;
}