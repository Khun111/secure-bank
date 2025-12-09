package com.example.authentication.dto; // A new package for DTOs

import com.example.authentication.model.ApproverProfile; // Import the ApproverProfile's Stage enum
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ApproverRequest {

    @NotNull(message = "Full name is required")
    private String fullName;

    @NotNull(message = "Email is required")
    @Email(message = "Must be a valid email format")
    private String email;

    @NotNull(message = "Approval stage is required")
    private ApproverProfile.Stage stage;

    @NotNull(message = "Limit amount is required")
    @Min(value = 0, message = "Limit amount cannot be negative")
    private BigDecimal limitAmount;
}