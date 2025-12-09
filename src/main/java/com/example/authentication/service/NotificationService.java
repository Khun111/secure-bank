package com.example.authentication.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.authentication.model.LoanApplication;
import com.example.authentication.util.EmailUtil;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class NotificationService {
    
    @Autowired
    private EmailUtil emailUtil;

    public void sendLoanApprovedNotification(LoanApplication loanApp) {
        try {
            String customerEmail = loanApp.getApplicantEmail();
            String customerName = loanApp.getApplicantName();
            BigDecimal loanAmount = loanApp.getAmount();
            
            String subject = "Loan Application Approved";
            String body = String.format("""
                <html>
                <body>
                    <h2>Loan Application Approved</h2>
                    <p>Dear %s,</p>
                    <p>We are pleased to inform you that your loan application has been <strong>approved and disbursed</strong>.</p>
                    
                    <h3>Loan Details:</h3>
                    <ul>
                        <li><strong>Loan Amount:</strong> ₦%,.2f</li>
                        <li><strong>Loan Type:</strong> %s</li>
                        <li><strong>Loan Reference:</strong> LN%d</li>
                        <li><strong>Disbursement Date:</strong> %s</li>
                    </ul>
                    
                    <p>The funds have been transferred to your account and should be available shortly.</p>
                    
                    <p>Thank you for choosing our services.</p>
                    
                    <br>
                    <p>Best regards,<br>Loan Management Team</p>
                </body>
                </html>
                """, customerName, loanAmount, loanApp.getLoanType(), loanApp.getId(), LocalDate.now());

            emailUtil.sendEmail(customerEmail, subject, body);
            log.info("Loan approval email sent to: {}", customerEmail);
            
        } catch (Exception e) {
            log.error("Failed to send loan approval notification for application: {}", loanApp.getId(), e);
            // Don't fail the entire approval process if notification fails
        }
    }

    public void sendLoanRejectedNotification(LoanApplication loanApp, String reason) {
        try {
            String subject = "Loan Application Update";
            String body = String.format("""
                <html>
                <body>
                    <h2>Loan Application Update</h2>
                    <p>Dear %s,</p>
                    <p>After careful review, we regret to inform you that your loan application has not been approved at this time.</p>
                    
                    <h3>Reason:</h3>
                    <p>%s</p>
                    
                    <p>We encourage you to review our requirements and consider applying again in the future.</p>
                    
                    <br>
                    <p>Best regards,<br>Loan Management Team</p>
                </body>
                </html>
                """, loanApp.getApplicantName(), reason);

            emailUtil.sendEmail(loanApp.getApplicantEmail(), subject, body);
            log.info("Loan rejection email sent to: {}", loanApp.getApplicantEmail());
            
        } catch (Exception e) {
            log.error("Failed to send loan rejection notification for application: {}", loanApp.getId(), e);
        }
    }

    public void sendRepaymentReminder(LoanApplication loanApp, BigDecimal dueAmount, LocalDate dueDate) {
        try {
            String subject = "Loan Repayment Reminder";
            String body = String.format("""
                <html>
                <body>
                    <h2>Loan Repayment Reminder</h2>
                    <p>Dear %s,</p>
                    <p>This is a friendly reminder that your loan repayment is due soon.</p>
                    
                    <h3>Repayment Details:</h3>
                    <ul>
                        <li><strong>Due Amount:</strong> ₦%,.2f</li>
                        <li><strong>Due Date:</strong> %s</li>
                        <li><strong>Loan Reference:</strong> LN%d</li>
                    </ul>
                    
                    <p>Please ensure sufficient funds are available in your account for automatic deduction.</p>
                    
                    <br>
                    <p>Best regards,<br>Loan Management Team</p>
                </body>
                </html>
                """, loanApp.getApplicantName(), dueAmount, dueDate, loanApp.getId());

            emailUtil.sendEmail(loanApp.getApplicantEmail(), subject, body);
            log.info("Repayment reminder sent for loan: {}", loanApp.getId());
            
        } catch (Exception e) {
            log.error("Failed to send repayment reminder for loan: {}", loanApp.getId(), e);
        }
    }

    public void sendGuarantorNotification(LoanApplication loanApp, String guarantorEmail) {
        try {
            String subject = "Guarantor Request - Loan Application";
            String body = String.format("""
                <html>
                <body>
                    <h2>Guarantor Request</h2>
                    <p>Dear Guarantor,</p>
                    <p>You have been listed as a guarantor for a loan application.</p>
                    
                    <h3>Application Details:</h3>
                    <ul>
                        <li><strong>Applicant:</strong> %s</li>
                        <li><strong>Loan Amount:</strong> ₦%,.2f</li>
                        <li><strong>Loan Type:</strong> %s</li>
                        <li><strong>Application Date:</strong> %s</li>
                    </ul>
                    
                    <p>Please ensure you are aware of your responsibilities as a guarantor.</p>
                    
                    <br>
                    <p>Best regards,<br>Loan Management Team</p>
                </body>
                </html>
                """, loanApp.getApplicantName(), loanApp.getAmount(), loanApp.getLoanType(), loanApp.getCreatedAt().toLocalDate());

            emailUtil.sendEmail(guarantorEmail, subject, body);
            log.info("Guarantor notification sent to: {}", guarantorEmail);
            
        } catch (Exception e) {
            log.error("Failed to send guarantor notification to: {}", guarantorEmail, e);
        }
    }
}
