package com.example.authentication.dto;

import com.example.authentication.model.User.Tier;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String fullName;
    private String email; 
    private String password;
    private Tier tier;
    private Tier requestedTier;
    private String address;
    private boolean authorizeTier;
    private String utilityBill;
    private String passportPhoto;
}
