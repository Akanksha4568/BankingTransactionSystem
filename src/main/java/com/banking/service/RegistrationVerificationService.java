
package com.banking.service;

import com.banking.model.AppUser;
import com.banking.model.Customer;
import com.banking.dto.request.RegistrationRequest;
import com.banking.model.RegistrationVerification;
import com.banking.repository.AppUserRepository;
import com.banking.repository.CustomerRepository;
import com.banking.repository.RegistrationVerificationRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class RegistrationVerificationService {

    private final RegistrationVerificationRepository verificationRepository;
    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final AccountApplicationService applicationService;
    private final EmailService emailService;
    private final KycSubmissionAccessService kycAccessService;
    private final PasswordSetupService passwordSetupService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private final SecureRandom secureRandom = new SecureRandom();

    public RegistrationVerificationService(
            RegistrationVerificationRepository verificationRepository,
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            AccountApplicationService applicationService,
            EmailService emailService,
            KycSubmissionAccessService kycAccessService,
            PasswordSetupService passwordSetupService) {

        this.verificationRepository = verificationRepository;
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.applicationService = applicationService;
        this.emailService = emailService;
        this.kycAccessService = kycAccessService;
        this.passwordSetupService = passwordSetupService;
    }

    public void startRegistration(RegistrationRequest request) {

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (appUserRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists.");
        }

        if (appUserRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists.");
        }

        verificationRepository.deleteByEmail(email);

        int otpNumber = secureRandom.nextInt(1000000);
        String otp = String.format("%06d", otpNumber);

        RegistrationVerification verification =
                new RegistrationVerification();

        verification.setUsername(username);
        verification.setEmail(email);
        verification.setFullName(request.getFullName().trim());
        verification.setPhone(request.getPhone().trim());
        verification.setAddress(request.getAddress().trim());
        verification.setAccountType(request.getAccountType().toUpperCase());

        verification.setOtpHash(passwordEncoder.encode(otp));
        verification.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        verification.setAttempts(0);

        verificationRepository.save(verification);

        emailService.sendRegistrationOtp(email, username, otp);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Map<String, Object> verifyOtp(String email, String otp) {

        if (email == null || email.trim().isEmpty()
                || otp == null || !otp.matches("[0-9]{6}")) {
            throw new IllegalArgumentException(
                    "Please provide a valid email and six-digit OTP.");
        }

        String normalizedEmail = email.trim().toLowerCase();

        RegistrationVerification verification =
                verificationRepository.findByEmail(normalizedEmail)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No pending registration found."));

        if (verification.getExpiresAt().isBefore(LocalDateTime.now())) {
            verificationRepository.deleteByEmail(normalizedEmail);
            throw new IllegalArgumentException(
                    "OTP has expired. Please register again.");
        }

        if (verification.getAttempts() >= 5) {
            verificationRepository.deleteByEmail(normalizedEmail);
            throw new IllegalArgumentException(
                    "Too many incorrect attempts. Please register again.");
        }

        if (!passwordEncoder.matches(otp, verification.getOtpHash())) {

            verificationRepository.incrementAttempts(
                    verification.getVerificationId());

            if (verification.getAttempts() + 1 >= 5) {
                verificationRepository.deleteByEmail(normalizedEmail);
                throw new IllegalArgumentException(
                        "Too many incorrect attempts. Please register again.");
            }

            throw new IllegalArgumentException(
                    "Incorrect OTP. Please try again.");
        }

        if (appUserRepository.existsByUsername(verification.getUsername())
                || appUserRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Username or email is already registered.");
        }

        AppUser user = new AppUser();
        user.setUsername(verification.getUsername());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(null);
        user.setRole("USER");
        user.setActive(false);

        Long userId = appUserRepository.save(user);

        Customer customer = new Customer();
        customer.setUserId(userId);
        customer.setFullName(verification.getFullName());
        customer.setPhone(verification.getPhone());
        customer.setAddress(verification.getAddress());

        Customer savedCustomer = customerRepository.save(customer);

        // Send password setup OTP after successful email verification.
        passwordSetupService.generatePasswordSetupOtp(
                userId,
                normalizedEmail
        );

        String kycToken = kycAccessService.createAccessToken(
                savedCustomer.getCustomerId(),
                verification.getAccountType()
        );

        verificationRepository.deleteByEmail(normalizedEmail);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("applicationId", null);
        response.put("kycToken", kycToken);
        response.put("passwordSetupOtpSent", true);
        response.put("status", "PASSWORD_SETUP_REQUIRED");

        return response;
    }
}
