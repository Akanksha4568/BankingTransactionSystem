
package com.banking.service;

import com.banking.repository.KycSubmissionAccessRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
public class KycSubmissionAccessService {

    private final KycSubmissionAccessRepository accessRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public KycSubmissionAccessService(
            KycSubmissionAccessRepository accessRepository) {
        this.accessRepository = accessRepository;
    }

    public String createAccessToken(Long customerId) {

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(token);

        accessRepository.save(
                customerId,
                tokenHash,
                LocalDateTime.now().plusHours(24)
        );

        return token;
    }

    public Long consumeAccessToken(String token) {

        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "KYC access token is required."
            );
        }

        String tokenHash = hashToken(token);

        Optional<Long> customerId =
                accessRepository.consumeToken(tokenHash);

        if (!customerId.isPresent()) {
            throw new IllegalArgumentException(
                    "KYC access token is invalid, expired, or already used."
            );
        }

        return customerId.get();
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            StringBuilder hex = new StringBuilder();

            for (byte value : hashBytes) {
                hex.append(String.format("%02x", value & 0xff));
            }

            return hex.toString();

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not process KYC access token.",
                    exception
            );
        }
    }
}
