
package com.banking.controller;

import com.banking.service.history.TransactionHistoryService;
import com.banking.service.transaction.DepositExecutionService;
import com.banking.service.transaction.WithdrawalExecutionService;
import com.banking.service.transaction.TransferExecutionService;
import com.banking.service.TransactionPinService;

import com.banking.dto.response.TransactionHistoryPageResponse;
import com.banking.dto.response.TransactionHistoryResponse;
import com.banking.dto.request.DepositRequest;
import com.banking.dto.request.WithdrawalRequest;
import com.banking.dto.request.TransferRequest;

import com.banking.model.BankTransaction;
import com.banking.model.AppUser;
import com.banking.repository.AppUserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transactions")
public class TransactionHistoryController {

    private final TransactionHistoryService transactionHistoryService;
    private final DepositExecutionService depositExecutionService;
    private final WithdrawalExecutionService withdrawalExecutionService;
    private final TransferExecutionService transferExecutionService;
    private final AppUserRepository appUserRepository;
    private final TransactionPinService transactionPinService;

    public TransactionHistoryController(
            TransactionHistoryService transactionHistoryService,
            DepositExecutionService depositExecutionService,
            WithdrawalExecutionService withdrawalExecutionService,
            TransferExecutionService transferExecutionService,
            AppUserRepository appUserRepository,
            TransactionPinService transactionPinService) {

        this.transactionHistoryService = transactionHistoryService;
        this.depositExecutionService = depositExecutionService;
        this.withdrawalExecutionService = withdrawalExecutionService;
        this.transferExecutionService = transferExecutionService;
        this.appUserRepository = appUserRepository;
        this.transactionPinService = transactionPinService;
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

        Long userId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                userId,
                request.getAccountId()
        );

        verifyPin(userId, request.getPin());

        BankTransaction transaction =
                depositExecutionService.executeDeposit(
                        request.getAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        userId
                );

        return toResponse(transaction);
    }

    @PostMapping("/withdraw")
    public TransactionHistoryResponse withdraw(
            @RequestBody WithdrawalRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                userId,
                request.getAccountId()
        );

        verifyPin(userId, request.getPin());

        BankTransaction transaction =
                withdrawalExecutionService.executeWithdrawal(
                        request.getAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        userId
                );

        return toResponse(transaction);
    }

    @PostMapping("/transfer")
    public TransactionHistoryResponse transfer(
            @RequestBody TransferRequest request,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        transactionHistoryService.validateAccountOwnership(
                userId,
                request.getFromAccountId()
        );

        verifyPin(userId, request.getPin());

        BankTransaction transaction =
                transferExecutionService.executeTransfer(
                        request.getFromAccountId(),
                        request.getToAccountId(),
                        request.getAmount(),
                        request.getIdempotencyKey(),
                        userId
                );

        return toResponse(transaction);
    }

    private void verifyPin(Long userId, String pin) {

        try {
            transactionPinService.verifyTransactionPin(userId, pin);

        } catch (IllegalArgumentException exception) {

            String message = exception.getMessage();

            HttpStatus status = "Incorrect transaction PIN.".equals(message)
                    ? HttpStatus.UNAUTHORIZED
                    : HttpStatus.BAD_REQUEST;

            throw new ResponseStatusException(status, message);
        }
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

    private TransactionHistoryResponse toResponse(
            BankTransaction transaction) {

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
}
