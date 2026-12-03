
package com.banking.service.failure;

import java.util.Optional;

import com.banking.exception.DuplicateTransactionException;
import com.banking.model.BankTransaction;
import com.banking.model.FailedTransaction;
import com.banking.model.TransactionAudit;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.FailedTransactionRepository;
import com.banking.repository.TransactionAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the persistent recording of failed banking transactions.
 *
 * <p>Failure details are stored separately from the original transaction
 * using a new database transaction. This helps preserve failure records
 * even when the main transaction is rolled back.</p>
 */
@Service
public class TransactionFailureService {

    private final BankTransactionRepository transactionRepository;
    private final FailedTransactionRepository failedTransactionRepository;
    private final TransactionAuditRepository auditRepository;

    /**
     * Creates the failure service with the required repositories.
     *
     * @param transactionRepository handles transaction records
     * @param failedTransactionRepository stores transaction failure details
     * @param auditRepository stores transaction audit records
     */
    public TransactionFailureService(
            BankTransactionRepository transactionRepository,
            FailedTransactionRepository failedTransactionRepository,
            TransactionAuditRepository auditRepository) {

        this.transactionRepository = transactionRepository;
        this.failedTransactionRepository = failedTransactionRepository;
        this.auditRepository = auditRepository;
    }

    /**
     * Records a failed transaction, its failure reason, and an audit event.
     *
     * <p>This method uses {@link Propagation#REQUIRES_NEW}, so its database
     * operations execute in an independent transaction. The original
     * transaction is marked as FAILED and saved using its idempotency key.
     * A corresponding failure record and audit entry are then created.</p>
     *
     * @param originalTransaction transaction details of the failed operation
     * @param actorUserId ID of the user who initiated the transaction
     * @param reason explanation of why the transaction failed
     * @throws DuplicateTransactionException if the idempotency key
     *                                        belongs to a different request
     * @throws IllegalStateException if an existing transaction cannot
     *                               be retrieved
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(
            BankTransaction originalTransaction,
            Long actorUserId,
            String reason) {

        // Create a separate FAILED transaction record
        originalTransaction.setTransactionId(null);
        originalTransaction.setStatus("FAILED");

        // Creates a new transaction with FAILED status
        Optional<Long> savedTransactionId =
                transactionRepository.saveIfAbsent(originalTransaction);

        if (!savedTransactionId.isPresent()) {

            BankTransaction existing =
                    transactionRepository.findByIdempotencyKey(
                            originalTransaction.getIdempotencyKey()
                    ).orElseThrow(() ->
                            new IllegalStateException(
                                    "Existing transaction could not be retrieved."
                            )
                    );

            boolean sameRequest =
                    originalTransaction.getTransactionType()
                            .equals(existing.getTransactionType())
                            && java.util.Objects.equals(
                            originalTransaction.getFromAccountId(),
                            existing.getFromAccountId()
                    )
                            && java.util.Objects.equals(
                            originalTransaction.getToAccountId(),
                            existing.getToAccountId()
                    )
                            && originalTransaction.getAmount()
                            .compareTo(existing.getAmount()) == 0;

            if (!sameRequest) {
                throw new DuplicateTransactionException(
                        "Idempotency key has already been used for another transaction."
                );
            }

            return;
        }

        Long transactionId = savedTransactionId.get();

        // Save the failure reason
        FailedTransaction failedTransaction = new FailedTransaction();
        failedTransaction.setTransactionId(transactionId);
        failedTransaction.setFailureReason(reason);

        failedTransactionRepository.save(failedTransaction);

        // Save the audit record
        TransactionAudit audit = new TransactionAudit();
        audit.setTransactionId(transactionId);
        audit.setActorUserId(actorUserId);
        audit.setAction("TRANSACTION_FAILED");
        audit.setDetails(reason);

        auditRepository.save(audit);
    }
}
