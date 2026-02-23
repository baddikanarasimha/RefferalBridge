package com.referralbridge.service.impl;

import com.referralbridge.entity.ReferralRequest;
import com.referralbridge.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.name}")
    private String appName;

    @Async
    public void sendVerificationEmail(User user) {
        String subject = "[" + appName + "] Please verify your email";
        String body = "Hi " + user.getFullName() + ",\n\n" +
                "Welcome to ReferralBridge! Please verify your email by clicking the link below:\n\n" +
                frontendUrl + "/verify-email?token=" + user.getVerificationToken() + "\n\n" +
                "This link will expire in 24 hours.\n\n" +
                "Best,\nThe ReferralBridge Team";
        sendEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendPasswordResetEmail(User user) {
        String subject = "[" + appName + "] Password Reset Request";
        String body = "Hi " + user.getFullName() + ",\n\n" +
                "We received a request to reset your password. Click the link below:\n\n" +
                frontendUrl + "/reset-password?token=" + user.getResetPasswordToken() + "\n\n" +
                "This link expires in 1 hour. If you didn't request this, please ignore this email.\n\n" +
                "Best,\nThe ReferralBridge Team";
        sendEmail(user.getEmail(), subject, body);
    }

    @Async
    public void sendReferralRequestEmail(ReferralRequest request) {
        String subject = "[" + appName + "] New Referral Request from " + request.getJobSeeker().getFullName();
        String body = "Hi " + request.getEmployee().getFullName() + ",\n\n" +
                request.getJobSeeker().getFullName() + " is requesting a referral at " + request.getTargetCompany() +
                " for the role of " + request.getTargetRole() + ".\n\n" +
                "Their message:\n\"" + request.getMessage() + "\"\n\n" +
                "Login to ReferralBridge to accept or decline this request:\n" +
                frontendUrl + "/dashboard/referrals\n\n" +
                "Best,\nThe ReferralBridge Team";
        sendEmail(request.getEmployee().getEmail(), subject, body);
    }

    @Async
    public void sendReferralAcceptedEmail(ReferralRequest request) {
        String subject = "[" + appName + "] 🎉 Your referral request was accepted!";
        String body = "Hi " + request.getJobSeeker().getFullName() + ",\n\n" +
                "Great news! " + request.getEmployee().getFullName() +
                " has accepted your referral request for " + request.getTargetRole() +
                " at " + request.getTargetCompany() + ".\n\n" +
                (request.getEmployeeNote() != null ? "Their note: \"" + request.getEmployeeNote() + "\"\n\n" : "") +
                "They will submit your referral in the company system soon. Good luck!\n\n" +
                "Best,\nThe ReferralBridge Team";
        sendEmail(request.getJobSeeker().getEmail(), subject, body);
    }

    @Async
    public void sendReferralRejectedEmail(ReferralRequest request) {
        String subject = "[" + appName + "] Referral Request Update";
        String body = "Hi " + request.getJobSeeker().getFullName() + ",\n\n" +
                "Unfortunately, " + request.getEmployee().getFullName() +
                " was unable to refer you for " + request.getTargetRole() +
                " at " + request.getTargetCompany() + " at this time.\n\n" +
                (request.getEmployeeNote() != null ? "Reason: \"" + request.getEmployeeNote() + "\"\n\n" : "") +
                "Don't be discouraged! There are other employees at " + request.getTargetCompany() +
                " who may be willing to refer you. Keep trying!\n\n" +
                "Best,\nThe ReferralBridge Team";
        sendEmail(request.getJobSeeker().getEmail(), subject, body);
    }

    @Async
    public void sendReferralSubmittedEmail(ReferralRequest request) {
        String subject = "[" + appName + "] 🚀 You've been referred!";
        String body = "Hi " + request.getJobSeeker().getFullName() + ",\n\n" +
                "Exciting news! " + request.getEmployee().getFullName() +
                " has submitted your referral for " + request.getTargetRole() +
                " at " + request.getTargetCompany() + "!\n\n" +
                "You should expect to hear from their HR team soon. Make sure your resume and LinkedIn are polished!\n\n" +
                "Best of luck,\nThe ReferralBridge Team";
        sendEmail(request.getJobSeeker().getEmail(), subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
