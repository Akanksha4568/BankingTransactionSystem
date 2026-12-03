
package com.banking.service.transaction;

import com.banking.model.Account;
import com.banking.model.BankTransaction;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.service.failure.TransactionFailureProcessor;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

@Service
public class TransferExecutionService {
    private static final Logger logger =
            LoggerFactory.getLogger(TransferExecutionService.class);
    private final TransferService transferService;
    private final TransactionFailureProcessor failureProcessor;
    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;

    public TransferExecutionService(
            TransferService transferService,
            TransactionFailureProcessor failureProcessor,
            AccountRepository accountRepository,
            BankTransactionRepository transactionRepository) {

        this.transferService = transferService;
        this.failureProcessor = failureProcessor;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    public BankTransaction executeTransfer(
            Long fromAccountId,
            Long toAccountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        long startTime = System.nanoTime();

        logger.info(
                "event=transaction_started operation=TRANSFER fromAccountId={} toAccountId={} thread={}",
                fromAccountId,
                toAccountId,
                Thread.currentThread().getName()
        );
        try {
            BankTransaction transaction = transferService.transfer(
                    fromAccountId,
                    toAccountId,
                    amount,
                    idempotencyKey,
                    actorUserId
            );

            long durationMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            logger.info(
                    "event=transaction_completed transactionId={} fromAccountId={} toAccountId={} operation=TRANSFER result=SUCCESS thread={} durationMs={}",
                    transaction.getTransactionId(),
                    fromAccountId,
                    toAccountId,
                    Thread.currentThread().getName(),
                    durationMs
            );

            return transaction;

        } catch (RuntimeException exception) {

            long durationMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            Long failedTransactionId = null;

            boolean validRequest =
                    fromAccountId != null
                            && toAccountId != null
                            && !fromAccountId.equals(toAccountId)
                            && amount != null
                            && amount.compareTo(BigDecimal.ZERO) > 0
                            && idempotencyKey != null
                            && !idempotencyKey.trim().isEmpty();

            if (validRequest) {
                try {
                    Account fromAccount = accountRepository
                            .findById(fromAccountId)
                            .orElse(null);

                    Account toAccount = accountRepository
                            .findById(toAccountId)
                            .orElse(null);

                    boolean keyAlreadyUsed =
                            transactionRepository
                                    .findByIdempotencyKey(idempotencyKey)
                                    .isPresent();

                    if (fromAccount != null
                            && toAccount != null
                            && !keyAlreadyUsed) {

                        BankTransaction failedTransaction =
                                new BankTransaction();

                        failedTransaction.setIdempotencyKey(idempotencyKey);
                        failedTransaction.setFromAccountId(fromAccountId);
                        failedTransaction.setToAccountId(toAccountId);
                        failedTransaction.setTransactionType("TRANSFER");
                        failedTransaction.setAmount(amount);
                        failedTransaction.setDescription("Account transfer");

                        failureProcessor.recordFailure(
                                failedTransaction,
                                actorUserId,
                                exception
                        );

                        failedTransactionId = transactionRepository
                                .findByIdempotencyKey(idempotencyKey)
                                .map(BankTransaction::getTransactionId)
                                .orElse(null);
                    }

                } catch (RuntimeException recordingException) {
                    exception.addSuppressed(recordingException);
                }
            }

            logger.error(
                    "event=transaction_failed transactionId={} operation=TRANSFER fromAccountId={} toAccountId={} result=FAILED thread={} durationMs={} errorCategory={}",
                    failedTransactionId,
                    fromAccountId,
                    toAccountId,
                    Thread.currentThread().getName(),
                    durationMs,
                    exception.getClass().getSimpleName(),
                    exception
            );

            throw exception;
        }
    }
}
