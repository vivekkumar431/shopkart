package com.shopkart.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationEmail(
        String email,
        String token
    ) {

        String link = frontendUrl
            + "/verify-email#token=" + token;

        String message = """
            Welcome to ShopKart!

            Please verify your email address using
            the following link:

            %s

            This link is valid for 24 hours.

            If you did not create this account,
            you can ignore this email.

            Regards,
            ShopKart Team
            """.formatted(link);

        send(email, "Verify your ShopKart account", message);
    }

    public void sendPasswordResetEmail(
        String email,
        String token
    ) {

        String link = frontendUrl
            + "/reset-password#token=" + token;

        String message = """
            We received a request to reset your
            ShopKart account password.

            Reset your password using this link:

            %s

            This link expires in 15 minutes.

            If you did not request a password reset,
            please ignore this email.

            Regards,
            ShopKart Security Team
            """.formatted(link);

        send(email, "Reset your ShopKart password", message);
    }

    public void sendPasswordChangedEmail(String email) {

        String message = """
            Your ShopKart password has been changed.

            Existing sessions have been invalidated.

            If you did not make this change,
            please contact ShopKart support immediately.

            Regards,
            ShopKart Security Team
            """;

        send(email, "ShopKart password changed", message);
    }

    private void send(
        String to,
        String subject,
        String body
    ) {

        SimpleMailMessage message =
            new SimpleMailMessage();

        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        mailSender.send(message);
    }
}