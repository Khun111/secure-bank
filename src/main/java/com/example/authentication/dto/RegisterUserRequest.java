package com.example.authentication.dto;

import com.example.authentication.model.User.Role;
import com.example.authentication.model.User.Tier;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterUserRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @NotBlank(message = "Role is required")
    private Role role;

    private String address;
    private Tier tier;
    private Tier requestedTier;
    private String bvn; // Bank Verification Number
    private String nin; // National Identification Number
    private String utilityBill;
    private String passportPhoto;
}
