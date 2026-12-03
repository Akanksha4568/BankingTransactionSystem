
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
public class WithdrawalExecutionService {
    private static final Logger logger =
            LoggerFactory.getLogger(WithdrawalExecutionService.class);
    private final WithdrawalService withdrawalService;
    private final TransactionFailureProcessor failureProcessor;
    private final AccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;

    public WithdrawalExecutionService(
            WithdrawalService withdrawalService,
            TransactionFailureProcessor failureProcessor,
            AccountRepository accountRepository,
            BankTransactionRepository transactionRepository) {

        this.withdrawalService = withdrawalService;
        this.failureProcessor = failureProcessor;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    public BankTransaction executeWithdrawal(
            Long accountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        long startTime = System.nanoTime();

        logger.info(
                "event=transaction_started operation=WITHDRAWAL accountId={} thread={}",
                accountId,
                Thread.currentThread().getName()
        );
        try {
            BankTransaction transaction = withdrawalService.withdraw(
                    accountId, amount, idempotencyKey, actorUserId
            );

            long durationMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            logger.info(
                    "event=transaction_completed transactionId={} accountId={} operation=WITHDRAWAL result=SUCCESS thread={} durationMs={}",
                    transaction.getTransactionId(),
                    accountId,
                    Thread.currentThread().getName(),
                    durationMs
            );

            return transaction;

        } catch (RuntimeException exception) {

            long durationMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            Long failedTransactionId = null;

            boolean validRequest =
                    accountId != null
                            && amount != null
                            && amount.compareTo(BigDecimal.ZERO) > 0
                            && idempotencyKey != null
                            && !idempotencyKey.trim().isEmpty();

            if (validRequest) {
                try {
                    Account account = accountRepository.findById(accountId)
                            .orElse(null);

                    boolean keyAlreadyUsed =
                            transactionRepository
                                    .findByIdempotencyKey(idempotencyKey)
                                    .isPresent();

                    if (account != null && !keyAlreadyUsed) {

                        BankTransaction failedTransaction =
                                new BankTransaction();

                        failedTransaction.setIdempotencyKey(idempotencyKey);
                        failedTransaction.setFromAccountId(accountId);
                        failedTransaction.setTransactionType("WITHDRAWAL");
                        failedTransaction.setAmount(amount);
                        failedTransaction.setDescription("Account withdrawal");

                        failureProcessor.recordFailure(
                                failedTransaction, actorUserId, exception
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
                    "event=transaction_failed transactionId={} operation=WITHDRAWAL accountId={} result=FAILED thread={} durationMs={} errorCategory={}",
                    failedTransactionId,
                    accountId,
                    Thread.currentThread().getName(),
                    durationMs,
                    exception.getClass().getSimpleName(),
                    exception
            );

            throw exception;
        }
    }
}
