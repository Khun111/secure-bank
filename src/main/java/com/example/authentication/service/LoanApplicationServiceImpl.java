package com.example.authentication.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.authentication.dto.LoanApplicationRequest;
import com.example.authentication.dto.LoanApplicationResponse;
import com.example.authentication.model.LoanApplication;
import com.example.authentication.model.User;
import com.example.authentication.repository.LoanApplicationRepository;
import com.example.authentication.repository.UserRepository;

@Service
public class LoanApplicationServiceImpl implements LoanApplicationService {
    @Autowired
    private LoanApplicationRepository loanApplicationRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public LoanApplicationResponse createLoanApplication(LoanApplicationRequest request) {
        User user = userRepository.findByEmail(request.getApplicantEmail());
        if (user == null) {
            throw new RuntimeException("User not found");
        }
        LoanApplication loanApplication = new LoanApplication();
        loanApplication.setUser(user);
        loanApplication.setLoanType(request.getLoanType());
        loanApplication.setAmount(request.getAmount());
        loanApplication.setStartDate(request.getStartDate());
        loanApplication.setMaturityDate(request.getMaturityDate());
        loanApplication.setDurationMonths(request.getDurationMonths());
        loanApplication.setApplicantName(request.getApplicantName());
        loanApplication.setApplicantEmail(request.getApplicantEmail());
        loanApplication.setAddress(request.getAddress());
        loanApplication.setNin(user.getNin());
        loanApplication.setBvn(user.getBvn());
        loanApplication.setGuarantors(request.getGuarantors());
        loanApplication.setValidId(request.getValidId());
        loanApplication.setBusinessName(request.getBusinessName());
        loanApplication.setBusinessAddress(request.getBusinessAddress());
        loanApplication.setCacDocument(request.getCacDocument());
        loanApplication.setCollateral(request.getCollateral());
        loanApplication.setGuarantorCheque(request.getGuarantorCheque());
        loanApplication.setApproverStage(request.getApproverStage());
        loanApplication.setCreatedAt(LocalDateTime.now());
        loanApplication.setUpdatedAt(LocalDateTime.now());
        LoanApplication savedLoanApplication = loanApplicationRepository.save(loanApplication);

        LoanApplicationResponse response = new LoanApplicationResponse();
            response.setId(savedLoanApplication.getId());
            response.setLoanType(loanApplication.getLoanType());
            response.setAmount(savedLoanApplication.getAmount());
            response.setStartDate(savedLoanApplication.getStartDate());
            response.setMaturityDate(savedLoanApplication.getMaturityDate());
            response.setDurationMonths(savedLoanApplication.getDurationMonths());
            response.setApprovalStatus(savedLoanApplication.getApprovalStatus());
            response.setApplicantName(loanApplication.getApplicantName());
            response.setApplicantEmail(savedLoanApplication.getApplicantEmail());
            response.setAddress(savedLoanApplication.getAddress());
            response.setGuarantors(savedLoanApplication.getGuarantors());
            response.setBusinessName(savedLoanApplication.getBusinessName());
            response.setBusinessAddress(savedLoanApplication.getBusinessAddress());
            response.setApproverStage(savedLoanApplication.getApproverStage());

            if (savedLoanApplication.getUser() != null) {
                response.setUserId(savedLoanApplication.getUser().getId());
            }
            return response;
    }
    
    @Override
    public List<LoanApplicationResponse> getAllLoanApplications() {
        List<LoanApplication> loanApplications = loanApplicationRepository.findAll();
        return loanApplications.stream().map( loanApplication -> {
            LoanApplicationResponse response = new LoanApplicationResponse();
            response.setId(loanApplication.getId());
            response.setLoanType(loanApplication.getLoanType());
            response.setAmount(loanApplication.getAmount());
            response.setStartDate(loanApplication.getStartDate());
            response.setMaturityDate(loanApplication.getMaturityDate());
            response.setDurationMonths(loanApplication.getDurationMonths());
            response.setApprovalStatus(loanApplication.getApprovalStatus());
            response.setApplicantName(loanApplication.getApplicantName());
            response.setApplicantEmail(loanApplication.getApplicantEmail());
            response.setAddress(loanApplication.getAddress());
            response.setGuarantors(loanApplication.getGuarantors());
            response.setBusinessName(loanApplication.getBusinessName());
            response.setBusinessAddress(loanApplication.getBusinessAddress());
            response.setApproverStage(loanApplication.getApproverStage());

            if (loanApplication.getUser() != null) {
                response.setUserId(loanApplication.getUser().getId());
            }
            return response;

        }).collect(Collectors.toList());
    }

    @Override
    public List<LoanApplicationResponse> getLoanApplicationsByUserId(Long userId) {
        List<LoanApplication> loanApplications = loanApplicationRepository.findAllByUserId(userId);
        return loanApplications.stream().map( loanApplication -> {
            LoanApplicationResponse response = new LoanApplicationResponse();
            response.setId(loanApplication.getId());
            response.setLoanType(loanApplication.getLoanType());
            response.setAmount(loanApplication.getAmount());
            response.setStartDate(loanApplication.getStartDate());
            response.setMaturityDate(loanApplication.getMaturityDate());
            response.setDurationMonths(loanApplication.getDurationMonths());
            response.setApprovalStatus(loanApplication.getApprovalStatus());
            response.setApplicantName(loanApplication.getApplicantName());
            response.setApplicantEmail(loanApplication.getApplicantEmail());
            response.setAddress(loanApplication.getAddress());
            response.setGuarantors(loanApplication.getGuarantors());
            response.setBusinessName(loanApplication.getBusinessName());
            response.setBusinessAddress(loanApplication.getBusinessAddress());
            response.setApproverStage(loanApplication.getApproverStage());

            if (loanApplication.getUser() != null) {
                response.setUserId(loanApplication.getUser().getId());
            }
            return response;

        }).collect(Collectors.toList());

    }


    @Override
    public LoanApplicationResponse getLoanApplicationById(Long loanApplicationId) {
        LoanApplication loanApplication = loanApplicationRepository.findById(loanApplicationId).orElse(null);
        if (loanApplication == null) {
            throw new RuntimeException("Loan application not found");
        }
        
        LoanApplicationResponse response = new LoanApplicationResponse();
            response.setId(loanApplication.getId());
            response.setLoanType(loanApplication.getLoanType());
            response.setAmount(loanApplication.getAmount());
            response.setStartDate(loanApplication.getStartDate());
            response.setMaturityDate(loanApplication.getMaturityDate());
            response.setDurationMonths(loanApplication.getDurationMonths());
            response.setApprovalStatus(loanApplication.getApprovalStatus());
            response.setApplicantName(loanApplication.getApplicantName());
            response.setApplicantEmail(loanApplication.getApplicantEmail());
            response.setAddress(loanApplication.getAddress());
            response.setGuarantors(loanApplication.getGuarantors());
            response.setBusinessName(loanApplication.getBusinessName());
            response.setBusinessAddress(loanApplication.getBusinessAddress());
            response.setApproverStage(loanApplication.getApproverStage());
            return response;
    }

    @Override
    public LoanApplicationResponse updateLoanApplication(LoanApplicationRequest request, Long id) {
        LoanApplication loanApplication = loanApplicationRepository.findById(id).orElse(null);
        if (loanApplication == null) {
            throw new RuntimeException("Loan application not found");
        }
        if (request.getLoanType() != null) loanApplication.setLoanType(request.getLoanType());
        if (request.getAmount() != null) loanApplication.setAmount(request.getAmount());
        if (request.getStartDate() != null) loanApplication.setStartDate(request.getStartDate());
        if (request.getMaturityDate() != null) loanApplication.setMaturityDate(request.getMaturityDate());
        if (request.getDurationMonths() != null) loanApplication.setDurationMonths(request.getDurationMonths());
        if (request.getApprovalStatus() != null) loanApplication.setApprovalStatus(request.getApprovalStatus());
        if (request.getApplicantName() != null) loanApplication.setApplicantName(request.getApplicantName());
        if (request.getApplicantEmail() != null) loanApplication.setApplicantEmail(request.getApplicantEmail());
        if (request.getAddress() != null) loanApplication.setAddress(request.getAddress());
        if (request.getGuarantors() != null) loanApplication.setGuarantors(request.getGuarantors());
        if (request.getValidId() != null) loanApplication.setValidId(request.getValidId());
        if (request.getBusinessName() != null) loanApplication.setBusinessName(request.getBusinessName());
        if (request.getBusinessAddress() != null) loanApplication.setBusinessAddress(request.getBusinessAddress());
        if (request.getCacDocument() != null) loanApplication.setCacDocument(request.getCacDocument());
        if (request.getCollateral() != null) loanApplication.setCollateral(request.getCollateral());
        if (request.getGuarantorCheque() != null) loanApplication.setGuarantorCheque(request.getGuarantorCheque());
        if (request.getApproverStage() != null) loanApplication.setApproverStage(request.getApproverStage());
        loanApplication.setUpdatedAt(LocalDateTime.now());
        LoanApplication savedLoanApplication = loanApplicationRepository.save(loanApplication);
        LoanApplicationResponse response = new LoanApplicationResponse(
            savedLoanApplication.getId(),
            savedLoanApplication.getUser() != null ? savedLoanApplication.getUser().getId() : null,
            savedLoanApplication.getLoanType(),
            savedLoanApplication.getAmount(),
            savedLoanApplication.getStartDate(),
            savedLoanApplication.getMaturityDate(),
            savedLoanApplication.getDurationMonths(),
            savedLoanApplication.getApprovalStatus(),
            savedLoanApplication.getApplicantName(),
            savedLoanApplication.getApplicantEmail(),
            savedLoanApplication.getAddress(),
            savedLoanApplication.getGuarantors(),
            savedLoanApplication.getBusinessName(),
            savedLoanApplication.getBusinessAddress(),
            savedLoanApplication.getApproverStage()
        );
        return response;
    }

    @Override
    public void deleteLoanApplication(Long loanApplicationId) {
        loanApplicationRepository.deleteById(loanApplicationId);
    }
    
}
