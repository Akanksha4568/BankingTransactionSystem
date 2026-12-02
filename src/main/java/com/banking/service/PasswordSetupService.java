
package com.banking.service;

import com.banking.model.AppUser;
import com.banking.dto.request.PasswordSetupRequest;
import com.banking.model.PasswordSetupToken;
import com.banking.repository.AppUserRepository;
import com.banking.repository.PasswordSetupTokenRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.security.SecureRandom;

@Service
public class PasswordSetupService {

    private final PasswordSetupTokenRepository tokenRepository;
    private final AppUserRepository appUserRepository;
    private final EmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public PasswordSetupService(
            PasswordSetupTokenRepository tokenRepository,
            AppUserRepository appUserRepository,
            EmailService emailService) {

        this.tokenRepository = tokenRepository;
        this.appUserRepository = appUserRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void completePasswordSetup(PasswordSetupRequest request) {

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        if (user.isActive()) {
            throw new IllegalArgumentException(
                    "Your account is already active");
        }

        PasswordSetupToken token = tokenRepository
                .findByUserIdForUpdate(user.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Password setup OTP not found. Please request a new one"));

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            tokenRepository.deleteByUserId(user.getUserId());
            throw new IllegalArgumentException(
                    "OTP has expired. Please request a new one");
        }

        if (token.getAttempts() >= 5) {
            tokenRepository.deleteByUserId(user.getUserId());
            throw new IllegalArgumentException(
                    "Maximum OTP attempts exceeded. Please request a new one");
        }

        if (!passwordEncoder.matches(
                request.getOtp(), token.getTokenHash())) {

            tokenRepository.incrementAttempts(token.getTokenId());

            throw new IllegalArgumentException("Incorrect OTP");
        }

        String encodedPassword =
                passwordEncoder.encode(request.getPassword());

        appUserRepository.updatePasswordAndActivate(
                user.getUserId(), encodedPassword);

        tokenRepository.deleteByUserId(user.getUserId());
    }
    public void generatePasswordSetupOtp(Long userId, String email) {

        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1000000)
        );

        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(userId);
        token.setTokenHash(passwordEncoder.encode(otp));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        token.setAttempts(0);

        tokenRepository.save(token);

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"));

        emailService.sendPasswordSetupOtp(
                email,
                user.getUsername(),
                otp
        );
    }
}
