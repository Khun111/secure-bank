package com.example.authentication.util;

import java.io.File;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import com.example.authentication.model.User;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Component
public class EmailUtil {

    private final JavaMailSender javaMailSender;

    public EmailUtil(JavaMailSender javaMailSender) {
        this.javaMailSender = javaMailSender;
    }

    public void sendEmail(String to, String subject, String body) throws MessagingException {
        // Logic to send email
        MimeMessage message = javaMailSender.createMimeMessage();
        MimeMessageHelper messageHelper = new MimeMessageHelper(message, true);
        messageHelper.setTo(to);
        messageHelper.setSubject(subject);
        messageHelper.setText(body, true); // Set to true for HTML content
        messageHelper.addAttachment("tog.jpg", new File("C:\\Users\\Dell\\Downloads\\Tog.jpg"));; // Example attachment

        javaMailSender.send(message);
    }

    public String generateOtp() {
        // Logic to generate a random OTP
        int otp = (int) (Math.random() * 900000) + 100000; // Generates a 4-digit OTP
        return String.valueOf(otp);
    }

    public void verifyEmail(String email, String subject, String body, String otp) {
        // Logic to send verification email with OTP
        try {
            sendEmail(email, subject, body);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send verification email: " + e.getMessage());
        }
    }
}
