package com.example.authentication.dto;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.authentication.model.ApproverProfile.Stage;
import lombok.Data;

@Data
public class ApproverDto {
    private Long id;
    private Stage stage;
    private BigDecimal limitAmount;
    private boolean otpEnabled;
    private boolean mustChangePassword;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UserSimplifiedDto user;
}
