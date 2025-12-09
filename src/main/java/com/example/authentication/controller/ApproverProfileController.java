package com.example.authentication.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.authentication.dto.ApiResponse;
import com.example.authentication.dto.ApproverDto;
import com.example.authentication.dto.ApproverRequest;
import com.example.authentication.model.ApproverProfile;
import com.example.authentication.service.ApproverProfileService;

@RestController
@RequestMapping("api/approver-profiles")
public class ApproverProfileController {
    @Autowired
    private ApproverProfileService approverProfileService;

    @PostMapping("/")
    public ResponseEntity<ApiResponse<ApproverDto>> createApproverProfile(@RequestBody ApproverRequest approverRequest) {
        return ResponseEntity.ok(ApiResponse.success("Approver profile created successfully", approverProfileService.createApproverProfile(approverRequest)));
    }

    @GetMapping("/")
    public ResponseEntity<ApiResponse<List<ApproverDto>>> getAllApproverProfiles() {
        return ResponseEntity.ok(ApiResponse.success("Approver profiles retrieved successfully", approverProfileService.getAllApproverProfiles()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApproverDto>> getApproverProfileById(@PathVariable Long id) {
        try {
            ApproverDto approverDto = approverProfileService.getApproverProfileById(id);
            return ResponseEntity.ok(ApiResponse.success("Approver profile retrieved successfully", approverDto));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to retrieve approver profile: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApproverDto>> updateApproverProfile(@PathVariable Long id, @RequestBody ApproverRequest approverRequest) {
        return ResponseEntity.ok(ApiResponse.success("Approver profile updated successfully", approverProfileService.updateApproverProfile(approverRequest, id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> deleteApproverProfile(@PathVariable Long id) {
        approverProfileService.deleteApproverProfile(id);
        return ResponseEntity.ok(ApiResponse.success("Approver profile deleted successfully", null));
    }
}
