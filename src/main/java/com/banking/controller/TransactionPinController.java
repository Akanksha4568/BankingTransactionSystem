
package com.banking.controller;

import com.banking.dto.request.TransactionPinRequest;
import com.banking.model.AppUser;
import com.banking.repository.AppUserRepository;
import com.banking.service.TransactionPinService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transactions/pin")
public class TransactionPinController {

    private final TransactionPinService transactionPinService;
    private final AppUserRepository appUserRepository;

    public TransactionPinController(
            TransactionPinService transactionPinService,
            AppUserRepository appUserRepository) {

        this.transactionPinService = transactionPinService;
        this.appUserRepository = appUserRepository;
    }

    @PostMapping("/setup")
    public String setupPin(
            @Valid @RequestBody TransactionPinRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        if (request.getPin() == null
                || !request.getPin().equals(request.getConfirmPin())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "PIN and confirmation PIN do not match."
            );
        }

        try {
            transactionPinService.createTransactionPin(
                    userId,
                    request.getPin()
            );

            return "Transaction PIN created successfully.";

        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    exception.getMessage()
            );
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage()
            );
        }
    }

    @GetMapping("/status")
    public boolean getPinStatus(Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return transactionPinService.hasTransactionPin(userId);
    }

    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        AppUser user = appUserRepository.findByUsername(
                authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated user not found."
        ));

        return user.getUserId();
    }
}
