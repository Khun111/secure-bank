package com.example.authentication.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.authentication.dto.ApproverDto;
import com.example.authentication.dto.LoginResponse;
import com.example.authentication.dto.RegisterUserRequest;
import com.example.authentication.dto.UpdateUserRequest;
import com.example.authentication.dto.UserDto;
import com.example.authentication.dto.UserSimplifiedDto;
import com.example.authentication.model.User.Role;
import com.example.authentication.model.ApproverProfile;
import com.example.authentication.model.ApproverProfile.Stage;
import com.example.authentication.model.CommercialAccount;
import com.example.authentication.model.User;
import com.example.authentication.repository.ApproverProfileRepository;
import com.example.authentication.repository.CommercialAccountRepository;
import com.example.authentication.repository.UserRepository;
import com.example.authentication.util.AuthUtil;
import com.example.authentication.util.EmailUtil;
import com.example.authentication.util.JwtUtil;

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommercialAccountService commercialAccountService;

    @Autowired
    private TokenService tokenService;
    
    @Autowired
    private EmailUtil emailUtil;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ApproverProfileRepository approverProfileRepository;

    @Override
    public User registerUser(RegisterUserRequest userDto) {
        if (userRepository.existsByEmail(userDto.getEmail())) {
            throw new RuntimeException("User with this email already exists");
        }
        
        // FIX: Only validate these fields for USER role, not for APPROVER/ADMIN
        if (userDto.getRole() == Role.USER) {
            if (userDto.getRequestedTier() == null) {
                throw new RuntimeException("Tier is required for users");
            }
            if (userDto.getBvn() == null || userDto.getBvn().isBlank()) {
                throw new RuntimeException("BVN is required for users");
            }
            if (userDto.getNin() == null || userDto.getNin().isBlank()) {
                throw new RuntimeException("NIN is required for users");
            }
            if (userRepository.existsByBvn(userDto.getBvn())) {
                throw new RuntimeException("BVN already exists");
            }
            if (userRepository.existsByNin(userDto.getNin())) {
                throw new RuntimeException("NIN already exists");
            }
        }

        User user = new User();
        user.setFullName(userDto.getFullName());
        user.setEmail(userDto.getEmail());
        user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        user.setRole(userDto.getRole());
        
        if (userDto.getAddress() != null) user.setAddress(userDto.getAddress());
        if (userDto.getBvn() != null) user.setBvn(userDto.getBvn());
        if (userDto.getNin() != null) user.setNin(userDto.getNin());
        if (userDto.getUtilityBill() != null) user.setUtilityBill(userDto.getUtilityBill());
        if (userDto.getPassportPhoto() != null) user.setPassportPhoto(userDto.getPassportPhoto());
        if (userDto.getTier() != null) user.setTier(userDto.getTier());
        if (userDto.getRequestedTier() != null) user.setRequestedTier(userDto.getRequestedTier());
        
        // FIX: Only set authorizeTier for USER role
        if (userDto.getRole() == Role.USER) {
            if (user.getTier().equals(user.getRequestedTier())) {
                user.setAuthorizeTier(true);
            } else {
                user.setAuthorizeTier(false);
            }
        }
        
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);
        
        // FIX: Only create commercial account for USER role
        if (userDto.getRole() == Role.USER) {
            commercialAccountService.getOrCreateCommercialAccount(savedUser);
        }

        String otp = emailUtil.generateOtp();
        tokenService.storeOtp(userDto.getEmail(), otp, 300);
        String subject = "Email Verification";
        String body = String.format(
            "<p>Hello %s,<br/>Your registration was successful.<br/>Kindly verify your email. Your otp is %s</p>",
            userDto.getFullName(), otp
        );
        emailUtil.verifyEmail(userDto.getEmail(), subject, body, otp);

        return savedUser;
    }

    @Override
    public LoginResponse loginUser(String email, String password) {
        User user = userRepository.findByEmail(email);
        
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }
        
        if (!user.isVerified() && !user.getRole().equals(Role.APPROVER)) {
            throw new RuntimeException("Email not verified");
        }
    
        // FIX: Only get account number for USER role, null for others
        String accountNumber = null;
        if (user.getRole() == Role.USER && user.getCommercialAccount() != null) {
            accountNumber = user.getCommercialAccount().getAccountNumber();
        }
    
        // FIX: Create UserDto with conditional account number
        UserDto userDto = new UserDto(
            user.getId(), 
            user.getFullName(), 
            user.getEmail(), 
            user.getPassword(), 
            user.getAddress(), 
            user.getTier(), 
            user.getRequestedTier(), 
            user.getRole(), 
            user.getBvn(), 
            user.getNin(), 
            user.isVerified(), 
            user.isAuthorizeTier(), 
            accountNumber  // This can be null for approvers/admins
        );
    
        LoginResponse loginResponse = new LoginResponse();
        
        if (user.getRole().equals(Role.APPROVER)) {
            ApproverProfile approverProfile = approverProfileRepository.findByUserId(user.getId()).orElse(null);
            if (approverProfile == null) {
                throw new RuntimeException("Approver profile not found");
            }
            UserSimplifiedDto userSimplifiedDto = new UserSimplifiedDto();
            userSimplifiedDto.setId(user.getId());
            userSimplifiedDto.setFullName(user.getFullName());
            userSimplifiedDto.setEmail(user.getEmail());
            userSimplifiedDto.setRole(user.getRole());
            
            ApproverDto approverDto = new ApproverDto();
            approverDto.setStage(approverProfile.getStage());
            approverDto.setLimitAmount(approverProfile.getLimitAmount());
            approverDto.setMustChangePassword(approverProfile.isMustChangePassword());
            approverDto.setCreatedAt(approverProfile.getCreatedAt());
            approverDto.setUpdatedAt(approverProfile.getUpdatedAt());
            approverDto.setUser(userSimplifiedDto);
            
            loginResponse.setApproverProfile(approverDto);
        }
        
        loginResponse.setUser(userDto);
        loginResponse.setTokens(tokenService.generateTokens(email, Map.of("role", user.getRole().name())));
        loginResponse.setExpiresIn(3600L);
        return loginResponse;
    }

    @Override
    public boolean validateOtp(String email, String otp) {
        User user = userRepository.findByEmail(email);
        // if (user == null) {
        //     throw new RuntimeException("User not found");
        // }
        String cachedOtp = tokenService.getOtp(email);
        if (cachedOtp == null) {
            throw new RuntimeException("OTP not found or expired");
        }
        if (!cachedOtp.equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }
        if (user != null) {
            user.setVerified(true);
            userRepository.save(user);
        }
        tokenService.deleteOtp(email);
        return true;
    }

    @Override
    public void sendOtp(String email) {
        User user = userRepository.findByEmail(email);
        // if (user == null) throw new RuntimeException("User not found");
        String otp = emailUtil.generateOtp();
        tokenService.storeOtp(email, otp, 300);
        String subject = "OTP Verification";
        String body = String.format("<p>Hello %s,<br/>Please use the below OTP for verification.<br/><strong>Your OTP is %s</strong></p>", (user != null) ? user.getFullName() : email.split("@")[0], otp);
        emailUtil.verifyEmail(email, subject, body, otp);
    }

    public List<User> getAllUsers() {
        // Logic to retrieve all users
        return userRepository.findAll();
    }

    public List<User> getAllUsersByAuthorizeTier(boolean authorizeTier) {
        // Logic to retrieve users by authorize tier
        return userRepository.findByAuthorizeTier(authorizeTier);
    }
    @Override
    public User getUserProfile(String email) {
        // Logic to retrieve user profile by email
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        return user; // Return the user profile
    }

    @Override
    public UserSimplifiedDto getUserById(Long id) {
        // Logic to retrieve user profile by email
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        
        UserSimplifiedDto dto = new UserSimplifiedDto(user.getId(), user.getFullName(), user.getEmail(), user.getPassword(), user.getRole());
        return dto; // Return the user profile
    }
    
    @Override
    public void updateUserProfile(UpdateUserRequest user) {
        User existingUser = userRepository.findByEmail(user.getEmail());
        if (existingUser == null) {
            throw new RuntimeException("User not found");
        }
        // Only update fields that are not null
        if (user.getFullName() != null) existingUser.setFullName(user.getFullName());
        if (user.getAddress() != null) existingUser.setAddress(user.getAddress());
        if (user.getTier() != null) existingUser.setTier(user.getTier());
        if (user.getUtilityBill() != null) existingUser.setUtilityBill(user.getUtilityBill());
        if (user.getPassportPhoto() != null) existingUser.setPassportPhoto(user.getPassportPhoto());
        if (user.getTier() != null) existingUser.setTier(user.getTier());
        if (user.getRequestedTier() != null) existingUser.setRequestedTier(user.getRequestedTier());
        if (existingUser.getTier().equals(existingUser.getRequestedTier())) {
            existingUser.setAuthorizeTier(true);
        } else {
            existingUser.setAuthorizeTier(false);
        }

        userRepository.save(existingUser); // Save the updated user
    }

    @Override
    public void deleteUser(Long userId) {
        // Logic to delete user by ID
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        userRepository.delete(user); // Delete the user
    }

    @Override
    public void resetPassword(String email, String newPassword) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        user.setPassword(passwordEncoder.encode(newPassword)); // Encode the new password
        userRepository.save(user); // Save the updated user
    }
}
