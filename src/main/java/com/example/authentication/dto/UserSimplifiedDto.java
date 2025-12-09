package com.example.authentication.dto;

import com.example.authentication.model.User.Role;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserSimplifiedDto {
    private Long id;
    private String fullName;
    private String email; 
    private String password;
    private Role role;
}
