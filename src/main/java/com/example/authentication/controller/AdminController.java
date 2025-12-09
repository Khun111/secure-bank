package com.example.authentication.controller;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.FeeUpdateRequest;
import com.example.authentication.model.FeeConfiguration;
import com.example.authentication.service.AdminConfigurationService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    
    @Autowired
    private AdminConfigurationService adminConfigService;

    @PostMapping("/fees")
    public ResponseEntity<ApiResponse<String>> updateFees(@RequestBody FeeUpdateRequest request) {
        try {
            adminConfigService.updateFeeConfiguration(
                FeeConfiguration.FeeType.MANAGEMENT_FEE, 
                request.getManagementFeePercent(), 
                null
            );
            adminConfigService.updateFeeConfiguration(
                FeeConfiguration.FeeType.INSURANCE_FEE,
                request.getInsuranceFeePercent(),
                null
            );
            adminConfigService.updateFeeConfiguration(
                FeeConfiguration.FeeType.PENALTY_FEE,
                request.getDefaultChargePercent(),
                null
            );
            
            return ResponseEntity.ok(ApiResponse.success("Fees updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/fees")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> getCurrentFees() {
        try {
            Map<String, BigDecimal> fees = new HashMap<>();
            
            FeeConfiguration mgmtFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.MANAGEMENT_FEE);
            fees.put("managementFeePercent", mgmtFee.getPercentageValue());
            
            FeeConfiguration insuranceFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.INSURANCE_FEE);
            fees.put("insuranceFeePercent", insuranceFee.getPercentageValue());
            
            FeeConfiguration penaltyFee = adminConfigService.getFeeConfiguration(FeeConfiguration.FeeType.PENALTY_FEE);
            fees.put("defaultChargePercent", penaltyFee.getPercentageValue());
            
            return ResponseEntity.ok(ApiResponse.success("Fees retrieved", fees));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}