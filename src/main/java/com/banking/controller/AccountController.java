
package com.banking.controller;

import com.banking.dto.request.AccountApplicationRequest;
import com.banking.dto.response.RecipientDetailsResponse;
import com.banking.model.Account;
import com.banking.model.AppUser;
import com.banking.repository.AppUserRepository;
import com.banking.service.AccountApplicationService;
import com.banking.service.AccountService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import com.banking.model.Customer;
import com.banking.repository.CustomerRepository;
import com.banking.repository.CustomerKycRepository;
import com.banking.service.TransactionPinService;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountApplicationService applicationService;
    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final CustomerKycRepository customerKycRepository;
    private final TransactionPinService transactionPinService;

    public AccountController(
            AccountService accountService,
            AccountApplicationService applicationService,
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            CustomerKycRepository customerKycRepository,
            TransactionPinService transactionPinService) {

        this.accountService = accountService;
        this.applicationService = applicationService;
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.customerKycRepository = customerKycRepository;
        this.transactionPinService = transactionPinService;
    }

    // Submit an account application after PIN and customer-detail verification
    @PostMapping("/apply")
    public Map<String, Object> submitApplication(
            @Valid @RequestBody AccountApplicationRequest request,
            Authentication authentication) {

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        Long applicationId = applicationService.submitApplication(
                user.getUserId(),
                request
        );

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Account application submitted successfully.");
        response.put("applicationId", applicationId);
        response.put("status", "PENDING");

        return response;
    }

    // Get accounts of the currently logged-in user
    @GetMapping("/my-accounts")
    public List<Account> getMyAccounts(Authentication authentication) {

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        return accountService.getAccountsByUserId(user.getUserId());
    }

    // Find a recipient using their phone number
    @PostMapping("/recipient-lookup")
    public RecipientDetailsResponse findRecipient(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        String phone = request.get("phone");

        AppUser sender = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        return accountService.findRecipientByPhone(
                phone,
                sender.getUserId()
        );
    }
    @GetMapping("/onboarding-status")
    public Map<String, Object> getOnboardingStatus(
            Authentication authentication) {

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        Customer customer = customerRepository.findByUserId(user.getUserId())
                .orElse(null);

        boolean kycVerified = customer != null
                && customerKycRepository.findByCustomerId(customer.getCustomerId())
                .map(kyc -> "VERIFIED".equalsIgnoreCase(kyc.getKycStatus()))
                .orElse(false);

        boolean pinConfigured =
                transactionPinService.hasTransactionPin(user.getUserId());

        boolean accountTypeAvailable = customer != null
                && customer.getAccountType() != null
                && !customer.getAccountType().trim().isEmpty();

        boolean applicationSubmitted =
                applicationService.getMyApplications(user.getUserId())
                        .stream()
                        .anyMatch(application ->
                                "PENDING".equalsIgnoreCase(application.getStatus())
                                        || "UNDER_REVIEW".equalsIgnoreCase(application.getStatus())
                                        || "APPROVED".equalsIgnoreCase(application.getStatus())
                        );

        Map<String, Object> response = new HashMap<>();
        response.put("kycVerified", kycVerified);
        response.put("pinConfigured", pinConfigured);
        response.put("accountTypeAvailable", accountTypeAvailable);
        response.put("accountApplicationSubmitted", applicationSubmitted);

        return response;
    }

    @PostMapping("/apply-after-pin")
    public Map<String, Object> submitApplicationAfterPin(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        Long applicationId = applicationService.submitApplicationAfterPinSetup(
                user.getUserId(),
                request.get("pin")
        );

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Account application submitted successfully.");
        response.put("applicationId", applicationId);
        response.put("status", "PENDING");

        return response;
    }
}
