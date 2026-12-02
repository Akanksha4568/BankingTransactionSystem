
package com.banking.controller;

import com.banking.model.AppUser;
import com.banking.model.AccountApplication;
import com.banking.repository.AppUserRepository;
import com.banking.service.AccountApplicationService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class AccountApplicationController {

    private final AccountApplicationService applicationService;
    private final AppUserRepository appUserRepository;

    public AccountApplicationController(
            AccountApplicationService applicationService,
            AppUserRepository appUserRepository) {

        this.applicationService = applicationService;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping("/my-applications")
    public List<AccountApplication> getMyApplications(
            Authentication authentication) {

        AppUser user = appUserRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found."
                ));

        return applicationService.getMyApplications(user.getUserId());
    }
}
