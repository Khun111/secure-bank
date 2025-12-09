package com.example.authentication.dto;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class FeeUpdateRequest {
    private BigDecimal managementFeePercent;
    private BigDecimal insuranceFeePercent;
    private BigDecimal defaultChargePercent;
}