package com.example.authentication.service;

import com.example.authentication.dto.ApproverDto;
import com.example.authentication.dto.ApproverRequest;
import com.example.authentication.dto.UserSimplifiedDto;
import com.example.authentication.model.ApproverProfile;
import com.example.authentication.model.ApproverProfile.Stage;
import com.example.authentication.model.User.Role;
import com.example.authentication.model.User;
import com.example.authentication.repository.ApproverProfileRepository;
import com.example.authentication.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ApproverProfileServiceImpl implements ApproverProfileService {

    @Autowired
    private ApproverProfileRepository approverProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Override
    public ApproverDto createApproverProfile(ApproverRequest approverRequest) {
        User user = userRepository.findByEmail(approverRequest.getEmail());
        ApproverDto dto = new ApproverDto();

        if (user == null) {
            User newUser = new User();
            newUser.setEmail(approverRequest.getEmail());
            newUser.setPassword(passwordEncoder.encode("Password@123"));
            newUser.setFullName(approverRequest.getFullName());
            newUser.setRole(Role.APPROVER);
            user = userRepository.save(newUser);
        }
    
        ApproverProfile profile = new ApproverProfile();
        profile.setStage(approverRequest.getStage());
        profile.setLimitAmount(approverRequest.getLimitAmount());
        profile.setMustChangePassword(true);
        profile.setCreatedAt(LocalDateTime.now());
        profile.setUpdatedAt(LocalDateTime.now());
        profile.setUser(user);
        ApproverProfile savedProfile = approverProfileRepository.save(profile);
 
        dto.setId(savedProfile.getId());
        dto.setStage(savedProfile.getStage());
        dto.setLimitAmount(savedProfile.getLimitAmount());
        dto.setMustChangePassword(savedProfile.isMustChangePassword());
        dto.setCreatedAt(savedProfile.getCreatedAt());
        dto.setUpdatedAt(savedProfile.getUpdatedAt());
    

        return dto;
    }
    
    @Override
    public void deleteApproverProfile(Long id) {
        ApproverProfile profile = approverProfileRepository.findById(id).orElse(null);
        if (profile == null) {
            throw new RuntimeException("Approver profile not found");
        }
        approverProfileRepository.delete(profile);
        userRepository.deleteById(profile.getUser().getId());
    }
    @Override
    public List<ApproverDto> getAllApproverProfiles() {
        List<ApproverProfile> profiles = approverProfileRepository.findAll(); // Or a custom query that joins
        return profiles.stream().map(profile -> {
            ApproverDto dto = new ApproverDto();
            dto.setId(profile.getId());
            dto.setStage(profile.getStage());
            dto.setLimitAmount(profile.getLimitAmount());
            dto.setMustChangePassword(profile.isMustChangePassword());
            dto.setCreatedAt(profile.getCreatedAt());
            dto.setUpdatedAt(profile.getUpdatedAt());

            // Handle lazy loading and map User to UserSimplifiedDto
            if (profile.getUser() != null) {
                // To avoid N+1 problem, consider fetching with JOIN FETCH in your repository query
                // Or if you only need the ID and email, you can fetch them directly without full initialization
                UserSimplifiedDto userDto = new UserSimplifiedDto();
                userDto.setId(profile.getUser().getId());
                userDto.setFullName(profile.getUser().getFullName());
                userDto.setEmail(profile.getUser().getEmail());
                dto.setUser(userDto);
            }
            return dto;
        }).collect(Collectors.toList());
    }
    
    @Override
    public ApproverDto getApproverProfileById(Long id) {
        ApproverDto dto = new ApproverDto();
        Optional<ApproverProfile> profile = approverProfileRepository.findById(id);
        if (profile.isEmpty()) {
            throw new RuntimeException("Approver profile not found");
        }
        dto.setId(profile.get().getId());
        dto.setLimitAmount(profile.get().getLimitAmount());
        dto.setMustChangePassword(profile.get().isMustChangePassword());
        dto.setStage(profile.get().getStage());

        if (profile.get().getUser() != null) {
            UserSimplifiedDto userDto = new UserSimplifiedDto();
                userDto.setId(profile.get().getUser().getId());
                userDto.setFullName(profile.get().getUser().getFullName());
                userDto.setEmail(profile.get().getUser().getEmail());
                dto.setUser(userDto);
        }
        return dto;
    }
    @Override
    public List<ApproverProfile> getApproverProfilesByStage(Stage stage) {
        return approverProfileRepository.findByStage(stage);
    }
    @Override
    public Optional<ApproverProfile> getApproverProfilesByUserId(Long userId) {
        return approverProfileRepository.findByUserId(userId);
    }
    @Override
    public List<ApproverProfile> getApproverProfilesByUserIdAndStage(Long userId, Stage stage) {
        return approverProfileRepository.findByStageAndUserId(stage, userId);
    }
    @Override
    public List<ApproverProfile> getApproverProfilesByStageAndLimitAmountGreaterThan(Stage stage,
            BigDecimal limitAmount) {
        return approverProfileRepository.findByStageAndLimitAmountGreaterThan(stage, limitAmount);
    }
    @Override
    public List<ApproverProfile> getApproverProfilesByStageAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount,
            BigDecimal limitAmount2, BigDecimal limitAmount3) {
        return approverProfileRepository.findByStageAndLimitAmountLessThan(stage, limitAmount);
    }
    @Override
    public List<ApproverProfile> getApproverProfilesByStageAndLimitAmountGreaterThanAndLimitAmountLessThan(Stage stage, BigDecimal limitAmount, BigDecimal limitAmount2) {
        return approverProfileRepository.findByStageAndLimitAmountGreaterThanAndLimitAmountLessThan(stage, limitAmount, limitAmount2);
    }
    @Override
    public ApproverDto updateApproverProfile(ApproverRequest approverRequest, Long id) {
        ApproverProfile profile = approverProfileRepository.findById(id).orElse(null);
        if (profile == null) {
            throw new RuntimeException("Approver profile not found");
        }
        if (approverRequest.getStage() != null) {
            if (profile.getStage() != approverRequest.getStage()) {
                profile.setStage(approverRequest.getStage());
            }
        }
        if (approverRequest.getLimitAmount() != null) {
            profile.setLimitAmount(approverRequest.getLimitAmount());
        }
        profile.setUpdatedAt(LocalDateTime.now());
        approverProfileRepository.save(profile);
        return getApproverProfileById(id);
    }
}
