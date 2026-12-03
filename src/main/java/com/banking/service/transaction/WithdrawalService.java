
package com.banking.service.transaction;

import com.banking.exception.DuplicateTransactionException;
import com.banking.exception.AccountNotFoundException;
import com.banking.model.Account;
import com.banking.model.BankTransaction;
import com.banking.model.TransactionAudit;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Implements the business logic for withdrawing money from bank accounts.
 *
 * <p>Validates withdrawal requests, locks the account row, checks available
 * balance, prevents duplicate requests, updates transaction status,
 * and records successful operations in the audit log.</p>
 */
@Service
public class WithdrawalService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final TransactionAuditRepository auditRepository;
    private final TransactionValidator transactionValidator;

    /**
     * Creates the withdrawal service with its required repositories
     * and transaction validator.
     *
     * @param accountRepository handles account retrieval and balance updates
     * @param transactionRepository handles transaction records
     * @param auditRepository handles transaction audit records
     * @param transactionValidator validates transaction business rules
     */
    public WithdrawalService(
            AccountRepository accountRepository,
            BankTransactionRepository transactionRepository,
            TransactionAuditRepository auditRepository,
            TransactionValidator transactionValidator) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditRepository = auditRepository;
        this.transactionValidator = transactionValidator;
    }

    /**
     * Withdraws the specified amount from an account.
     *
     * <p>The operation runs within a database transaction. The account
     * row is locked during processing to protect against concurrent
     * balance modifications. An idempotency key prevents duplicate
     * withdrawals. The debit, status update, and audit record are
     * committed atomically.</p>
     *
     * @param accountId ID of the account from which money is withdrawn
     * @param amount amount to withdraw
     * @param idempotencyKey unique key identifying the withdrawal request
     * @param actorUserId ID of the user initiating the withdrawal
     * @return the completed withdrawal transaction
     * @throws IllegalArgumentException if the idempotency key is missing
     * @throws AccountNotFoundException if the account does not exist
     * @throws DuplicateTransactionException if the key belongs to
     *                                       a different transaction request
     * @throws IllegalStateException if the debit or status update fails
     */
    @Transactional
    public BankTransaction withdraw(
            Long accountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        // Step 1: Validate idempotency key
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Idempotency key is required."
            );
        }

        // Step 2: Validate withdrawal amount
        transactionValidator.validateAmount(amount);

        // Step 3: Lock the account row
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() ->
                        new AccountNotFoundException("Account does not exist.")
                );

        // Step 4: Validate account status
        transactionValidator.validateAccount(account);

        // Step 5: Check whether this request was already processed
        Optional<BankTransaction> existingTransaction =
                transactionRepository.findByIdempotencyKey(idempotencyKey);

        if (existingTransaction.isPresent()) {

            BankTransaction existing = existingTransaction.get();

            boolean sameRequest =
                    "WITHDRAWAL".equals(existing.getTransactionType())
                            && accountId.equals(existing.getFromAccountId())
                            && amount.compareTo(existing.getAmount()) == 0;

            if (!sameRequest) {
                throw new DuplicateTransactionException(
                        "Idempotency key has already been used for another transaction."
                );
            }

            return existing;
        }

        // Step 6: Validate sufficient balance
        transactionValidator.validateSufficientBalance(account, amount);

        // Step 7: Create pending transaction
        BankTransaction transaction = new BankTransaction();

        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setFromAccountId(accountId);
        transaction.setToAccountId(null);
        transaction.setTransactionType("WITHDRAWAL");
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transaction.setDescription("Account withdrawal");

        // Step 8: Save transaction only if idempotency key is unused
        Optional<Long> savedTransactionId =
                transactionRepository.saveIfAbsent(transaction);

        if (!savedTransactionId.isPresent()) {

            BankTransaction existing =
                    transactionRepository.findByIdempotencyKey(idempotencyKey)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Transaction already exists but could not be retrieved."
                                    )
                            );

            boolean sameRequest =
                    "WITHDRAWAL".equals(existing.getTransactionType())
                            && accountId.equals(existing.getFromAccountId())
                            && amount.compareTo(existing.getAmount()) == 0;

            if (!sameRequest) {
                throw new DuplicateTransactionException(
                        "Idempotency key has already been used for another transaction."
                );
            }

            return existing;
        }

        Long transactionId = savedTransactionId.get();

        // Step 9: Debit account balance
        int updatedRows =
                accountRepository.debitAccountBalance(accountId, amount);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Withdrawal failed. Insufficient balance or inactive account."
            );
        }

        // Step 10: Update transaction status
        int statusUpdated =
                transactionRepository.updateStatus(
                        transactionId, "SUCCESS"
                );

        if (statusUpdated != 1) {
            throw new IllegalStateException(
                    "Withdrawal failed. Transaction status could not be updated."
            );
        }

        // Step 11: Save transaction audit
        TransactionAudit audit = new TransactionAudit();

        audit.setTransactionId(transactionId);
        audit.setActorUserId(actorUserId);
        audit.setAction("WITHDRAWAL_SUCCESS");
        audit.setDetails(
                "Withdrawal of " + amount + " completed successfully."
        );

        auditRepository.save(audit);

        // Step 12: Return completed transaction
        return transactionRepository.findById(transactionId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Transaction record not found."
                        )
                );
    }
}
