
package com.banking.service;

import com.banking.model.AppUser;
import com.banking.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class TransactionPinService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public TransactionPinService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder) {

        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean hasTransactionPin(Long userId) {

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found.")
                );

        return user.getTransactionPinHash() != null
                && !user.getTransactionPinHash().trim().isEmpty();
    }

    public void createTransactionPin(Long userId, String pin) {

        validatePin(pin);

        String pinHash = passwordEncoder.encode(pin);

        boolean saved = appUserRepository.setTransactionPinIfAbsent(
                userId,
                pinHash
        );

        if (!saved) {
            throw new IllegalStateException(
                    "Transaction PIN is already set."
            );
        }
    }

    public void verifyTransactionPin(Long userId, String pin) {

        validatePin(pin);

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found.")
                );

        String storedHash = user.getTransactionPinHash();

        if (storedHash == null
                || !passwordEncoder.matches(pin, storedHash)) {

            throw new IllegalArgumentException(
                    "Incorrect transaction PIN."
            );
        }
    }

    private void validatePin(String pin) {

        if (pin == null || !pin.matches("\\d{4}")) {
            throw new IllegalArgumentException(
                    "Transaction PIN must contain exactly 4 digits."
            );
        }
    }
}
