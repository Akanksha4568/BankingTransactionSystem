
package com.banking.service.transaction;

import com.banking.model.Account;
import com.banking.model.BankTransaction;
import com.banking.model.TransactionAudit;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.banking.exception.DuplicateTransactionException;
import com.banking.exception.AccountNotFoundException;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Implements the business logic for depositing money into bank accounts.
 *
 * <p>Validates deposit requests, locks the account row, prevents duplicate
 * requests using idempotency keys, credits the account balance, updates
 * transaction status, and records successful operations in the audit log.</p>
 */
@Service
public class DepositService {

    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final TransactionAuditRepository auditRepository;
    private final TransactionValidator transactionValidator;

    /**
     * Creates the deposit service with its required repositories
     * and transaction validator.
     *
     * @param accountRepository handles account retrieval and balance updates
     * @param transactionRepository handles transaction records
     * @param auditRepository handles transaction audit records
     * @param transactionValidator validates transaction business rules
     */
    public DepositService(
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
     * Deposits the specified amount into an account.
     *
     * <p>The operation runs within a database transaction. The account
     * row is locked during processing to protect against concurrent
     * balance modifications. An idempotency key prevents duplicate
     * deposits. The balance credit, transaction status update, and
     * audit record are committed atomically.</p>
     *
     * @param accountId ID of the account receiving the deposit
     * @param amount amount to deposit
     * @param idempotencyKey unique key identifying the deposit request
     * @param actorUserId ID of the user initiating the deposit
     * @return the completed deposit transaction
     * @throws IllegalArgumentException if the idempotency key is missing
     *                                  or has been used for a different request
     * @throws AccountNotFoundException if the account does not exist
     * @throws DuplicateTransactionException if the key belongs to
     *                                       a different transaction request
     * @throws IllegalStateException if the balance or transaction status
     *                               cannot be updated
     */
    @Transactional
    public BankTransaction deposit(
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

        // Step 2: Validate amount
        transactionValidator.validateAmount(amount);

        // Step 3: Lock the account row
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() ->
                        new AccountNotFoundException("Account does not exist.")
                );

        // Step 4: Validate account status
        transactionValidator.validateAccount(account);

        // Step 5: Check idempotency key
        Optional<BankTransaction> existingTransaction =
                transactionRepository.findByIdempotencyKey(idempotencyKey);

        if (existingTransaction.isPresent()) {

            BankTransaction existing = existingTransaction.get();

            boolean sameRequest =
                    "DEPOSIT".equals(existing.getTransactionType())
                            && accountId.equals(existing.getToAccountId())
                            && amount.compareTo(existing.getAmount()) == 0;

            if (!sameRequest) {
                throw new DuplicateTransactionException(
                        "Idempotency key has already been used for another transaction."
                );
            }

            return existing;
        }

        // Step 6: Create pending transaction
        BankTransaction transaction = new BankTransaction();

        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setFromAccountId(null);
        transaction.setToAccountId(accountId);
        transaction.setTransactionType("DEPOSIT");
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transaction.setDescription("Account deposit");

        // Step 7: Save transaction if key is unused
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
                    "DEPOSIT".equals(existing.getTransactionType())
                            && accountId.equals(existing.getToAccountId())
                            && amount.compareTo(existing.getAmount()) == 0;

            if (!sameRequest) {
                throw new IllegalArgumentException(
                        "Idempotency key has already been used for another transaction."
                );
            }

            return existing;
        }

        Long transactionId = savedTransactionId.get();

        // Step 8: Credit account balance
        int updatedRows =
                accountRepository.creditAccountBalance(accountId, amount);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "Deposit failed. Account balance was not updated."
            );
        }

        // Step 9: Update transaction status
        int statusUpdated =
                transactionRepository.updateStatus(
                        transactionId, "SUCCESS"
                );

        if (statusUpdated != 1) {
            throw new IllegalStateException(
                    "Deposit failed. Transaction status could not be updated."
            );
        }

        // Step 10: Save audit record
        TransactionAudit audit = new TransactionAudit();

        audit.setTransactionId(transactionId);
        audit.setActorUserId(actorUserId);
        audit.setAction("DEPOSIT_SUCCESS");
        audit.setDetails(
                "Deposit of " + amount + " completed successfully."
        );

        auditRepository.save(audit);

        // Step 11: Return completed transaction
        return transactionRepository.findById(transactionId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Transaction record not found."
                        )
                );
    }
}
