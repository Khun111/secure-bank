package com.example.authentication.service;

import java.util.List;

import com.example.authentication.dto.LoginResponse;
import com.example.authentication.dto.RegisterUserRequest;
import com.example.authentication.dto.UpdateUserRequest;
import com.example.authentication.dto.UserSimplifiedDto;
import com.example.authentication.model.User;

public interface UserService {
    User registerUser(RegisterUserRequest user);
    LoginResponse loginUser(String email, String password);
    User getUserProfile(String email);
    UserSimplifiedDto getUserById(Long id);
    List<User> getAllUsers();
    List<User> getAllUsersByAuthorizeTier(boolean authorizeTier);
    void updateUserProfile(UpdateUserRequest user);
    void deleteUser(Long userId);
    void resetPassword(String email, String newPassword);
    void sendOtp(String email);
    boolean validateOtp(String email, String otp);
}