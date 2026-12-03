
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

/**
 * Processes deposit, withdrawal, and transfer requests asynchronously
 * using a fixed-size thread pool and a bounded task queue.
 *
 * <p>The bounded queue limits the number of waiting tasks, while the
 * fixed-size pool controls concurrent transaction execution. Tasks
 * submitted after the pool and queue reach capacity are rejected
 * using the configured rejection policy.</p>
 */
@Service
public class BoundedTransactionProcessor {

    private final DepositExecutionService depositExecutionService;
    private final WithdrawalExecutionService withdrawalExecutionService;
    private final TransferExecutionService transferExecutionService;

    private final ThreadPoolExecutor executor;

    /**
     * Initializes the transaction processor and its bounded thread pool.
     *
     * @param depositExecutionService handles deposit execution
     * @param withdrawalExecutionService handles withdrawal execution
     * @param transferExecutionService handles transfer execution
     * @param poolSize maximum number of worker threads
     * @param queueCapacity maximum number of waiting tasks
     * @throws IllegalArgumentException if pool size or queue capacity
     *                                  is not positive
     */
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

    /**
     * Submits a deposit request for asynchronous execution.
     *
     * @param accountId ID of the account receiving the deposit
     * @param amount amount to deposit
     * @param idempotencyKey unique key identifying the request
     * @param actorUserId ID of the user initiating the deposit
     * @return a future containing the completed deposit transaction
     */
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

    /**
     * Submits a withdrawal request for asynchronous execution.
     *
     * @param accountId ID of the account from which money is withdrawn
     * @param amount amount to withdraw
     * @param idempotencyKey unique key identifying the request
     * @param actorUserId ID of the user initiating the withdrawal
     * @return a future containing the completed withdrawal transaction
     */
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

    /**
     * Submits a transfer request for asynchronous execution.
     *
     * @param fromAccountId ID of the sender account
     * @param toAccountId ID of the receiver account
     * @param amount amount to transfer
     * @param idempotencyKey unique key identifying the request
     * @param actorUserId ID of the user initiating the transfer
     * @return a future containing the completed transfer transaction
     */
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

    /**
     * Returns the number of worker threads currently executing tasks.
     *
     * @return active worker thread count
     */
    public int getActiveThreadCount() {
        return executor.getActiveCount();
    }

    /**
     * Returns the number of tasks currently waiting in the queue.
     *
     * @return queued task count
     */
    public int getQueueSize() {
        return executor.getQueue().size();
    }

    /**
     * Returns the total number of tasks completed by the executor.
     *
     * @return completed task count
     */
    public long getCompletedTaskCount() {
        return executor.getCompletedTaskCount();
    }

    /**
     * Returns the configured maximum number of worker threads.
     *
     * @return maximum thread pool size
     */
    public int getPoolSize() {
        return executor.getMaximumPoolSize();
    }

    /**
     * Gracefully shuts down the transaction executor when the
     * Spring application is being destroyed.
     *
     * <p>Waits up to 30 seconds for submitted tasks to finish.
     * If termination does not occur within that period, remaining
     * tasks are interrupted. The interrupt status is restored if
     * the shutdown process is interrupted.</p>
     */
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
