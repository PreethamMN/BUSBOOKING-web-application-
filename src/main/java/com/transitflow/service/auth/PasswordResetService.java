package com.transitflow.service.auth;

import com.transitflow.config.AppProperties;
import com.transitflow.domain.enums.NotificationType;
import com.transitflow.domain.model.PasswordResetToken;
import com.transitflow.domain.model.User;
import com.transitflow.exception.ResourceNotFoundException;
import com.transitflow.exception.ValidationException;
import com.transitflow.repository.PasswordResetTokenRepository;
import com.transitflow.repository.UserRepository;
import com.transitflow.service.notification.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Service managing password reset tokens and secure credential recovery.
 */
@Service
@Transactional
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final int TOKEN_EXPIRY_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final Clock clock;
    private final String baseUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                NotificationService notificationService,
                                Clock clock,
                                AppProperties appProperties) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.clock = clock;
        String configuredBase = appProperties != null && appProperties.baseUrl() != null
                ? appProperties.baseUrl().replaceAll("/+$", "")
                : "http://localhost:8080";
        this.baseUrl = configuredBase;
    }

    public PasswordResetService(UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository,
                                PasswordEncoder passwordEncoder,
                                NotificationService notificationService,
                                Clock clock) {
        this(userRepository, tokenRepository, passwordEncoder, notificationService, clock, null);
    }

    /**
     * Creates a single-use, 30-minute password reset token and logs/emails the URL.
     */
    public String createResetToken(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No user found with email: " + email));

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String tokenHash = hashToken(rawToken);

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime expiresAt = now.plusMinutes(TOKEN_EXPIRY_MINUTES);

        PasswordResetToken resetToken = new PasswordResetToken(user, tokenHash, expiresAt);
        tokenRepository.save(resetToken);

        String resetLink = baseUrl + "/reset-password?token=" + rawToken;
        log.info("PASSWORD RESET LINK generated for {}: {}", email, resetLink);

        try {
            notificationService.sendNotification(
                    user.getId(),
                    "Password Reset Request",
                    "We received a request to reset your password. Please click or open the link below to set a new password (valid for " +
                            TOKEN_EXPIRY_MINUTES + " minutes):\n\n" + resetLink,
                    NotificationType.PASSWORD_RESET
            );
        } catch (Exception ex) {
            log.warn("Failed to dispatch password reset email to {}: {}", email, ex.getMessage());
        }

        return rawToken;
    }

    /**
     * Resets user password using the provided single-use token.
     */
    public void resetPassword(String rawToken, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match");
        }

        String tokenHash = hashToken(rawToken);
        PasswordResetToken token = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ValidationException("Invalid or expired password reset token"));

        LocalDateTime now = LocalDateTime.now(clock);
        if (token.isUsed() || token.isExpired(now)) {
            throw new ValidationException("Invalid or expired password reset token");
        }

        User user = token.getUser();
        user.changePasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.markUsed(now);
        tokenRepository.save(token);

        log.info("Password successfully reset for user: {}", user.getEmail());
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
