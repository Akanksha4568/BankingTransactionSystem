
package com.banking.controller;

import com.banking.dto.request.RegistrationRequest;
import com.banking.dto.request.VerifyOtpRequest;
import com.banking.dto.request.LoginRequest;
import com.banking.dto.response.LoginResponse;
import com.banking.dto.request.PasswordSetupRequest;

import com.banking.service.AuthService;
import com.banking.service.PasswordSetupService;
import com.banking.service.RegistrationVerificationService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.Map;
import com.banking.dto.request.ChangeTemporaryPasswordRequest;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationVerificationService verificationService;
    private final PasswordSetupService passwordSetupService;

    public AuthController(
            AuthService authService,
            RegistrationVerificationService verificationService,
            PasswordSetupService passwordSetupService) {

        this.authService = authService;
        this.verificationService = verificationService;
        this.passwordSetupService = passwordSetupService;
    }

    // Step 1: Submit registration details and receive an OTP.
    @PostMapping("/register")
    public Map<String, String> register(
            @Valid @RequestBody RegistrationRequest request) {

        verificationService.startRegistration(request);

        Map<String, String> response = new HashMap<>();
        response.put("message",
                "Registration details received. Please verify your email using the OTP sent to you.");
        response.put("status", "OTP_SENT");

        return response;
    }

    // Step 2: Verify email OTP and generate temporary KYC access.
    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request) {

        Map<String, Object> response = verificationService.verifyOtp(
                request.getEmail(),
                request.getOtp()
        );

        response.put(
                "message",
                "Email verified successfully. A password setup OTP has been sent to your email."
        );
        response.put("status", "PASSWORD_SETUP_REQUIRED");

        return response;
    }

    // Existing login endpoint remains unchanged.
    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request) {

        return authService.login(
                request.getUsername(),
                request.getPassword()
        );
    }

    @PostMapping("/setup-password")
    public ResponseEntity<?> setupPassword(
            @Valid @RequestBody PasswordSetupRequest request) {

        passwordSetupService.completePasswordSetup(request);

        Map<String, String> response = new HashMap<>();
        response.put("message",
                "Password set successfully. You can now log in.");
        response.put("status", "ACCOUNT_ACTIVATED");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-temporary-password")
    public ResponseEntity<?> changeTemporaryPassword(
            @Valid @RequestBody ChangeTemporaryPasswordRequest request,
            Authentication authentication) {

        authService.changeTemporaryPassword(
                authentication.getName(),
                request.getNewPassword(),
                request.getConfirmPassword()
        );

        Map<String, String> response = new HashMap<>();

        response.put(
                "message",
                "Password changed successfully. Please log in again using your new password."
        );

        response.put("status", "PASSWORD_CHANGED");

        return ResponseEntity.ok(response);
    }
}
