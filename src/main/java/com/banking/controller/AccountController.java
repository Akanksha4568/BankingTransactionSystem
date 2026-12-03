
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

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountApplicationService applicationService;
    private final AppUserRepository appUserRepository;

    public AccountController(
            AccountService accountService,
            AccountApplicationService applicationService,
            AppUserRepository appUserRepository) {

        this.accountService = accountService;
        this.applicationService = applicationService;
        this.appUserRepository = appUserRepository;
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
}
