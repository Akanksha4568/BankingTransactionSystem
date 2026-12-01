
package com.banking.service.batch;

import com.banking.model.BankTransaction;
import com.banking.service.transaction.DepositExecutionService;
import com.banking.service.transaction.TransferExecutionService;
import com.banking.service.transaction.WithdrawalExecutionService;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class BoundedTransactionProcessor {

    private final DepositExecutionService depositExecutionService;
    private final WithdrawalExecutionService withdrawalExecutionService;
    private final TransferExecutionService transferExecutionService;

    private final ThreadPoolExecutor executor;

    public BoundedTransactionProcessor(
            DepositExecutionService depositExecutionService,
            WithdrawalExecutionService withdrawalExecutionService,
            TransferExecutionService transferExecutionService,
            @Value("${banking.transaction-pool.size:10}") int poolSize,
            @Value("${banking.transaction-pool.queue-capacity:1000}") int queueCapacity) {

        if (poolSize <= 0 || queueCapacity <= 0) {
            throw new IllegalArgumentException(
                    "Thread pool size and queue capacity must be positive."
            );
        }

        this.depositExecutionService = depositExecutionService;
        this.withdrawalExecutionService = withdrawalExecutionService;
        this.transferExecutionService = transferExecutionService;

        AtomicInteger threadNumber = new AtomicInteger(1);

        ThreadFactory threadFactory = task -> {
            Thread thread = new Thread(
                    task,
                    "bank-transaction-worker-" + threadNumber.getAndIncrement()
            );

            thread.setDaemon(false);
            return thread;
        };

        this.executor = new ThreadPoolExecutor(
                poolSize,
                poolSize,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                threadFactory,
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    public CompletableFuture<BankTransaction> submitDeposit(
            Long accountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        return CompletableFuture.supplyAsync(
                () -> depositExecutionService.executeDeposit(
                        accountId,
                        amount,
                        idempotencyKey,
                        actorUserId
                ),
                executor
        );
    }

    public CompletableFuture<BankTransaction> submitWithdrawal(
            Long accountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        return CompletableFuture.supplyAsync(
                () -> withdrawalExecutionService.executeWithdrawal(
                        accountId,
                        amount,
                        idempotencyKey,
                        actorUserId
                ),
                executor
        );
    }

    public CompletableFuture<BankTransaction> submitTransfer(
            Long fromAccountId,
            Long toAccountId,
            BigDecimal amount,
            String idempotencyKey,
            Long actorUserId) {

        return CompletableFuture.supplyAsync(
                () -> transferExecutionService.executeTransfer(
                        fromAccountId,
                        toAccountId,
                        amount,
                        idempotencyKey,
                        actorUserId
                ),
                executor
        );
    }

    public int getActiveThreadCount() {
        return executor.getActiveCount();
    }

    public int getQueueSize() {
        return executor.getQueue().size();
    }

    public long getCompletedTaskCount() {
        return executor.getCompletedTaskCount();
    }

    public int getPoolSize() {
        return executor.getMaximumPoolSize();
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();

        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
