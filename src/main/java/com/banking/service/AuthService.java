package com.banking.service;

import com.banking.exception.InvalidCredentialsException;
import com.banking.repository.AppUserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.banking.model.AppUser;
import com.banking.dto.response.LoginResponse;
import java.util.Optional;
import com.banking.model.Customer;
import com.banking.repository.CustomerRepository;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomerRepository customerRepository;

    public AuthService(
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            JwtService jwtService) {

        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.jwtService = jwtService;
    }

    @Transactional
    public Long register(
            String username,
            String email,
            String password,
            String fullName,
            String phone,
            String address) {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number is required.");
        }

        if (address == null || address.trim().isEmpty()) {
            throw new IllegalArgumentException("Address is required.");
        }

        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (appUserRepository.existsByUsername(username.trim())) {
            throw new IllegalArgumentException("Username already exists.");
        }

        if (appUserRepository.existsByEmail(email.trim())) {
            throw new IllegalArgumentException("Email already exists.");
        }

        AppUser user = new AppUser();

        user.setUsername(username.trim());
        user.setEmail(email.trim());
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("USER");
        user.setActive(true);

        Long userId = appUserRepository.save(user);

        Customer customer = new Customer();

        customer.setUserId(userId);
        customer.setFullName(fullName.trim());
        customer.setPhone(phone.trim());
        customer.setAddress(address.trim());

        customerRepository.save(customer);

        return userId;
    }


    public LoginResponse login(String username, String password) {

        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        AppUser user = appUserRepository.findByUsername(username.trim())
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid username or password."
                        )
                );

        if (!user.isActive()) {
            throw new IllegalArgumentException("Your account is inactive.");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new InvalidCredentialsException(
                    "Invalid username or password."
            );
        }

        if (user.isMustChangePassword()) {

            if (user.getTemporaryPasswordExpiresAt() == null
                    || !user.getTemporaryPasswordExpiresAt()
                    .isAfter(LocalDateTime.now())) {

                throw new InvalidCredentialsException(
                        "Your temporary password has expired. Please contact the bank."
                );
            }

            if (user.isTemporaryPasswordUsed()) {
                throw new InvalidCredentialsException(
                        "Your temporary password has already been used. Please contact the bank."
                );
            }

            boolean claimed = appUserRepository.claimTemporaryPasswordLogin(
                    user.getUserId()
            );

            if (!claimed) {
                throw new InvalidCredentialsException(
                        "Your temporary password has already been used or expired. Please contact the bank."
                );
            }

            String token = jwtService.generateTemporaryPasswordToken(user);

            return new LoginResponse(
                    user.getUserId(),
                    user.getUsername(),
                    user.getRole(),
                    token,
                    true
            );
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                token,
                false
        );
    }

    public void changeTemporaryPassword(
            String username,
            String newPassword,
            String confirmPassword) {

        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "New password is required."
            );
        }

        if (newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Passwords do not match."
            );
        }

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid user."
                        )
                );

        if (!user.isMustChangePassword()) {
            throw new IllegalArgumentException(
                    "Password change is not required."
            );
        }

        if (user.getTemporaryPasswordExpiresAt() == null
                || user.getTemporaryPasswordExpiresAt()
                .isBefore(LocalDateTime.now())) {

            throw new InvalidCredentialsException(
                    "Your temporary password has expired."
            );
        }

        String encodedPassword =
                passwordEncoder.encode(newPassword);

        appUserRepository.updatePasswordAndActivate(
                user.getUserId(),
                encodedPassword
        );
    }

	public boolean verifyPassword(String username, String password) {

    if (username == null || username.trim().isEmpty()
            || password == null || password.trim().isEmpty()) {
        return false;
    }

    AppUser user = appUserRepository.findByUsername(username.trim())
            .orElseThrow(() ->
                    new InvalidCredentialsException(
                            "Invalid username or password."
                    )
            );

    if (!user.isActive()) {
        throw new InvalidCredentialsException(
                "Invalid username or password."
        );
    }

    return passwordEncoder.matches(
            password,
            user.getPasswordHash()
    );
}
}