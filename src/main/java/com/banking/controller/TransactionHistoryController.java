package com.banking.controller;

import com.banking.service.history.TransactionHistoryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.banking.dto.response.TransactionHistoryPageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.banking.service.transaction.DepositExecutionService;

import com.banking.dto.request.DepositRequest;
import com.banking.model.BankTransaction;
import com.banking.dto.response.TransactionHistoryResponse;
import com.banking.dto.request.WithdrawalRequest;
import com.banking.dto.request.TransferRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.banking.service.transaction.WithdrawalExecutionService;
import com.banking.service.transaction.TransferExecutionService;

import com.banking.service.AuthService;
import com.banking.repository.AppUserRepository;
import com.banking.model.AppUser;
import com.banking.exception.InvalidCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transactions")
public class TransactionHistoryController {

    private final TransactionHistoryService transactionHistoryService;
    private final DepositExecutionService depositExecutionService;
    private final WithdrawalExecutionService withdrawalExecutionService;
    private final TransferExecutionService transferExecutionService;
private final AuthService authService;
private final AppUserRepository appUserRepository;

    public TransactionHistoryController(
            TransactionHistoryService transactionHistoryService,
            DepositExecutionService depositExecutionService,
            WithdrawalExecutionService withdrawalExecutionService,
            TransferExecutionService transferExecutionService,
AuthService authService,
AppUserRepository appUserRepository) {

        this.transactionHistoryService = transactionHistoryService;
        this.depositExecutionService = depositExecutionService;
        this.withdrawalExecutionService = withdrawalExecutionService;
        this.transferExecutionService = transferExecutionService;
this.authService = authService;
this.appUserRepository = appUserRepository;
    }

    @GetMapping("/history")
    public TransactionHistoryPageResponse getTransactionHistory(

            @RequestParam Long accountId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,

            @RequestParam(required = false) String transactionType,
            @RequestParam(required = false) String status,

            Authentication authentication) {

        Long authenticatedUserId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                authenticatedUserId,
                accountId
        );

        return transactionHistoryService.getTransactionHistoryPage(
                accountId,
                page,
                size,
                transactionType,
                status
        );
    }

    @PostMapping("/deposit")
    public TransactionHistoryResponse deposit(
            @RequestBody DepositRequest request,
            Authentication authentication) {

        Long authenticatedUserId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                authenticatedUserId,
                request.getAccountId()
        );

        BankTransaction transaction =
                depositExecutionService.executeDeposit(
                        request.getAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        authenticatedUserId
                );

        return new TransactionHistoryResponse(
                transaction.getTransactionId(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }

    @PostMapping("/withdraw")
    public TransactionHistoryResponse withdraw(
            @RequestBody WithdrawalRequest request,
            Authentication authentication) {

        Long authenticatedUserId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                authenticatedUserId,
                request.getAccountId()
        );

        BankTransaction transaction =
                withdrawalExecutionService.executeWithdrawal(
                        request.getAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        authenticatedUserId
                );

        return new TransactionHistoryResponse(
                transaction.getTransactionId(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }

    @PostMapping("/transfer")
    public TransactionHistoryResponse transfer(
            @RequestBody TransferRequest request,
            Authentication authentication) {

        Long authenticatedUserId = getAuthenticatedUserId(authentication);

        boolean passwordValid = authService.verifyPassword(
                authentication.getName(),
                request.getConfirmationPassword()
        );

        if (!passwordValid) {
            throw new InvalidCredentialsException(
                    "Incorrect password. Transfer cancelled."
            );
        }

        transactionHistoryService.validateAccountOwnership(
                authenticatedUserId,
                request.getFromAccountId()
        );

        BankTransaction transaction =
                transferExecutionService.executeTransfer(
                        request.getFromAccountId(),
                        request.getToAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        authenticatedUserId
                );

        return new TransactionHistoryResponse(
                transaction.getTransactionId(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required."
            );
        }

        String username = authentication.getName();

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found."
                ));

        return user.getUserId();
    }

}