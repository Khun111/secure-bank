package com.example.authentication.service;

import com.example.authentication.dto.ApproverDto;
import com.example.authentication.dto.ApproverRequest;
import com.example.authentication.model.ApproverProfile;
import com.example.authentication.model.ApproverProfile.Stage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ApproverProfileService {
    ApproverDto createApproverProfile(ApproverRequest approverRequest);
    ApproverDto updateApproverProfile(ApproverRequest approverRequest, Long id);
    void deleteApproverProfile(Long id);
    List<ApproverDto> getAllApproverProfiles();
    ApproverDto getApproverProfileById(Long id);
    List<ApproverProfile> getApproverProfilesByStage(Stage stage);
    Optional<ApproverProfile> getApproverProfilesByUserId(Long userId);
    List<ApproverProfile> getApproverProfilesByUserIdAndStage(Long userId, Stage stage);
    List<ApproverProfile> getApproverProfilesByStageAndLimitAmountGreaterThan(Stage stage, BigDecimal limitAmount);
    List<ApproverProfile> getApproverProfilesByStageAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount, BigDecimal limitAmount2, BigDecimal limitAmount3);
    List<ApproverProfile> getApproverProfilesByStageAndLimitAmountGreaterThanAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount, BigDecimal limitAmount2);
}
