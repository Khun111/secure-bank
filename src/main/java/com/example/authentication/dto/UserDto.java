package com.example.authentication.dto;

import com.example.authentication.model.User.Role;
import com.example.authentication.model.User.Tier;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String fullName;
    private String email; 
    private String password;
    private String address;
    private Tier tier;
    private Tier requestedTier;
    private Role role;
    private String bvn;
    private String nin;
    private boolean isVerified;
    private boolean authorizeTier;
    private String commercialAccountNumber;
}
