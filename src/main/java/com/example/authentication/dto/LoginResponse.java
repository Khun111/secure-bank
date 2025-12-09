package com.example.authentication.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponse {
    private Map<String, String> tokens;
    private String type = "Bearer";
    private UserDto user;
    private Long expiresIn;
    private ApproverDto approverProfile;
}
