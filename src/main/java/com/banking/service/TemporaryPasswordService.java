
package com.banking.service;

import com.banking.model.AppUser;
import com.banking.repository.AppUserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class TemporaryPasswordService {

    private final AppUserRepository appUserRepository;
    private final EmailService emailService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    private static final String CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$!";

    private static final int PASSWORD_LENGTH = 10;

    public TemporaryPasswordService(
            AppUserRepository appUserRepository,
            EmailService emailService) {

        this.appUserRepository = appUserRepository;
        this.emailService = emailService;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public void generateAndSendTemporaryPassword(AppUser user) {

        StringBuilder password = new StringBuilder();

        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            int index = secureRandom.nextInt(CHARACTERS.length());
            password.append(CHARACTERS.charAt(index));
        }

        String temporaryPassword = password.toString();

        String passwordHash = passwordEncoder.encode(temporaryPassword);

        LocalDateTime expiryTime = LocalDateTime.now().plusHours(24);

        appUserRepository.setTemporaryPassword(
                user.getUserId(),
                passwordHash,
                expiryTime
        );

        emailService.sendTemporaryPasswordEmail(
                user.getEmail(),
                user.getUsername(),
                temporaryPassword
        );
    }
}
