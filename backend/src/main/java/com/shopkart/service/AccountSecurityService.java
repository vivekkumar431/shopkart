package com.shopkart.service;

import com.shopkart.entity.*;
import com.shopkart.enums.AccountTokenType;
import com.shopkart.repository.*;
import com.shopkart.util.TokenUtils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class AccountSecurityService {

    private static final Logger log =
        LoggerFactory.getLogger(AccountSecurityService.class);

    private final UserRepository userRepository;
    private final AccountTokenRepository tokenRepository;
    private final RefreshTokenRepository refreshRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.security.verification-expiry-minutes}")
    private long verificationExpiry;

    @Value("${app.security.reset-expiry-minutes}")
    private long resetExpiry;

    public AccountSecurityService(
        UserRepository userRepository,
        AccountTokenRepository tokenRepository,
        RefreshTokenRepository refreshRepository,
        PasswordEncoder passwordEncoder,
        EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.refreshRepository = refreshRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public void sendVerification(String email) {

        userRepository.findByEmail(normalize(email))
            .ifPresent(found -> {

                User user = lockUser(found.getId());

                if (!user.isEmailVerified()
                    && user.isEnabled()) {

                    String token = createToken(
                        user,
                        AccountTokenType.EMAIL_VERIFICATION,
                        verificationExpiry
                    );

                    String recipient = user.getEmail();

                    afterCommit(() ->
                        emailService.sendVerificationEmail(
                            recipient,
                            token
                        )
                    );
                }
            });
    }

    @Transactional
    public void verifyEmail(String rawToken) {

        AccountToken token = validateToken(
            rawToken,
            AccountTokenType.EMAIL_VERIFICATION
        );

        User user = token.getUser();

        user.setEmailVerified(true);

        token.setUsed(true);

        userRepository.save(user);

        tokenRepository.saveAndFlush(token);

        tokenRepository.invalidateTokens(
            user.getId(),
            AccountTokenType.EMAIL_VERIFICATION
        );
    }

    @Transactional
    public void forgotPassword(String email) {

        userRepository.findByEmail(normalize(email))
            .ifPresent(found -> {

                User user = lockUser(found.getId());

                if (user.isEnabled()
                    && user.isEmailVerified()) {

                    String token = createToken(
                        user,
                        AccountTokenType.PASSWORD_RESET,
                        resetExpiry
                    );

                    String recipient = user.getEmail();

                    afterCommit(() ->
                        emailService.sendPasswordResetEmail(
                            recipient,
                            token
                        )
                    );
                }
            });
    }

    @Transactional
    public void resetPassword(
        String rawToken,
        String newPassword
    ) {

        validatePassword(newPassword);

        AccountToken token = validateToken(
            rawToken,
            AccountTokenType.PASSWORD_RESET
        );

        User user = token.getUser();

        token.setUsed(true);

        tokenRepository.saveAndFlush(token);

        updatePassword(user, newPassword);
    }

    @Transactional
    public void changePassword(
        String email,
        String currentPassword,
        String newPassword
    ) {

        validatePassword(newPassword);

        User found = userRepository.findByEmail(email)
            .orElseThrow(this::invalidToken);

        User user = lockUser(found.getId());

        if (!passwordEncoder.matches(
            currentPassword,
            user.getPassword()
        )) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Current password is incorrect"
            );
        }

        updatePassword(user, newPassword);
    }

    private void updatePassword(
        User user,
        String newPassword
    ) {

        if (passwordEncoder.matches(
            newPassword,
            user.getPassword()
        )) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Choose a different password"
            );
        }

        user.setPassword(
            passwordEncoder.encode(newPassword)
        );

        user.incrementTokenVersion();

        userRepository.saveAndFlush(user);

        tokenRepository.invalidateTokens(
            user.getId(),
            AccountTokenType.PASSWORD_RESET
        );

        refreshRepository.revokeAllByUserId(
            user.getId()
        );

        String recipient = user.getEmail();

        afterCommit(() ->
            emailService.sendPasswordChangedEmail(recipient)
        );
    }

    private String createToken(
        User user,
        AccountTokenType type,
        long expiryMinutes
    ) {

        tokenRepository.invalidateTokens(
            user.getId(),
            type
        );

        String rawToken = TokenUtils.generateToken();

        AccountToken token = new AccountToken(
            user,
            TokenUtils.hashToken(rawToken),
            type,
            Instant.now().plus(
                expiryMinutes,
                ChronoUnit.MINUTES
            )
        );

        tokenRepository.save(token);

        return rawToken;
    }

    private AccountToken validateToken(
        String rawToken,
        AccountTokenType type
    ) {

        AccountToken token = tokenRepository
            .findForUpdate(
                TokenUtils.hashToken(rawToken),
                type
            )
            .orElseThrow(this::invalidToken);

        if (token.isUsed()
            || !token.getExpiresAt().isAfter(Instant.now())
            || !token.getUser().isEnabled()) {

            throw invalidToken();
        }

        return token;
    }

    private User lockUser(Long id) {

        return userRepository.findByIdForUpdate(id)
            .orElseThrow(this::invalidToken);
    }

    private void validatePassword(String password) {

        if (password.length() < 12
            || password.getBytes(
                StandardCharsets.UTF_8
            ).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Password must contain at least 12 characters"
                + " and at most 72 UTF-8 bytes"
            );
        }
    }

    private String normalize(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException invalidToken() {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Invalid or expired token"
        );
    }

    private void afterCommit(Runnable action) {

        TransactionSynchronizationManager
            .registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        try {
                            action.run();
                        } catch (RuntimeException exception) {

                            log.warn(
                                "Account notification delivery failed"
                            );
                        }
                    }
                }
            );
    }
}