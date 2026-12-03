package com.banking.service;

import com.banking.exception.InvalidCredentialsException;
import com.banking.repository.AppUserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.banking.model.AppUser;
import com.banking.dto.response.LoginResponse;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository appUserRepository,
            JwtService jwtService) {

        this.appUserRepository = appUserRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.jwtService = jwtService;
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

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                token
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