
package com.banking.service.batch;

import com.banking.model.BankTransaction;
import com.banking.service.transaction.DepositExecutionService;
import com.banking.service.transaction.TransferExecutionService;
import com.banking.service.transaction.WithdrawalExecutionService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BoundedTransactionProcessorTest {

    private DepositExecutionService depositService;
    private WithdrawalExecutionService withdrawalService;
    private TransferExecutionService transferService;

    private BoundedTransactionProcessor processor;

    private static final Long ACTOR_USER_ID = 3L;

    @BeforeEach
    void setUp() {

        depositService = mock(DepositExecutionService.class);
        withdrawalService = mock(WithdrawalExecutionService.class);
        transferService = mock(TransferExecutionService.class);

        processor = new BoundedTransactionProcessor(
                depositService,
                withdrawalService,
                transferService,
                2,
                5
        );
    }

    @AfterEach
    void cleanUp() {
        processor.shutdown();
    }

    @Test
    void shouldExecuteDepositThroughThreadPool() throws Exception {

        BankTransaction transaction = mock(BankTransaction.class);

        when(depositService.executeDeposit(
                1L,
                new BigDecimal("500.00"),
                "DEPOSIT-TEST",
                ACTOR_USER_ID
        )).thenReturn(transaction);

        CompletableFuture<BankTransaction> result =
                processor.submitDeposit(
                        1L,
                        new BigDecimal("500.00"),
                        "DEPOSIT-TEST",
                        ACTOR_USER_ID
                );

        assertSame(transaction, result.get(5, TimeUnit.SECONDS));

        verify(depositService, times(1)).executeDeposit(
                1L,
                new BigDecimal("500.00"),
                "DEPOSIT-TEST",
                ACTOR_USER_ID
        );
    }

    @Test
    void shouldExecuteWithdrawalThroughThreadPool() throws Exception {

        BankTransaction transaction = mock(BankTransaction.class);

        when(withdrawalService.executeWithdrawal(
                1L,
                new BigDecimal("200.00"),
                "WITHDRAW-TEST",
                ACTOR_USER_ID
        )).thenReturn(transaction);

        CompletableFuture<BankTransaction> result =
                processor.submitWithdrawal(
                        1L,
                        new BigDecimal("200.00"),
                        "WITHDRAW-TEST",
                        ACTOR_USER_ID
                );

        assertSame(transaction, result.get(5, TimeUnit.SECONDS));

        verify(withdrawalService, times(1)).executeWithdrawal(
                1L,
                new BigDecimal("200.00"),
                "WITHDRAW-TEST",
                ACTOR_USER_ID
        );
    }

    @Test
    void shouldExecuteTransferThroughThreadPool() throws Exception {

        BankTransaction transaction = mock(BankTransaction.class);

        when(transferService.executeTransfer(
                1L,
                2L,
                new BigDecimal("300.00"),
                "TRANSFER-TEST",
                ACTOR_USER_ID
        )).thenReturn(transaction);

        CompletableFuture<BankTransaction> result =
                processor.submitTransfer(
                        1L,
                        2L,
                        new BigDecimal("300.00"),
                        "TRANSFER-TEST",
                        ACTOR_USER_ID
                );

        assertSame(transaction, result.get(5, TimeUnit.SECONDS));

        verify(transferService, times(1)).executeTransfer(
                1L,
                2L,
                new BigDecimal("300.00"),
                "TRANSFER-TEST",
                ACTOR_USER_ID
        );
    }

    @Test
    void shouldRejectTasksWhenThreadPoolAndQueueAreFull()
            throws Exception {

        CountDownLatch taskStarted = new CountDownLatch(1);
        CountDownLatch releaseTask = new CountDownLatch(1);

        BankTransaction transaction = mock(BankTransaction.class);

        processor.shutdown();

        processor = new BoundedTransactionProcessor(
                depositService,
                withdrawalService,
                transferService,
                1,
                1
        );

        when(depositService.executeDeposit(
                anyLong(),
                any(BigDecimal.class),
                anyString(),
                anyLong()
        )).thenAnswer(invocation -> {

            taskStarted.countDown();

            if (!releaseTask.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Test task timed out");
            }

            return transaction;
        });

        try {

            CompletableFuture<BankTransaction> firstTask =
                    processor.submitDeposit(
                            1L,
                            new BigDecimal("100.00"),
                            "TASK-1",
                            ACTOR_USER_ID
                    );

            assertTrue(
                    taskStarted.await(5, TimeUnit.SECONDS),
                    "First task did not start"
            );

            CompletableFuture<BankTransaction> secondTask =
                    processor.submitDeposit(
                            1L,
                            new BigDecimal("100.00"),
                            "TASK-2",
                            ACTOR_USER_ID
                    );

            assertEquals(1, processor.getQueueSize());

            assertThrows(
                    RejectedExecutionException.class,
                    () -> processor.submitDeposit(
                            1L,
                            new BigDecimal("100.00"),
                            "TASK-3",
                            ACTOR_USER_ID
                    )
            );

            assertEquals(1, processor.getPoolSize());

            releaseTask.countDown();

            assertSame(
                    transaction,
                    firstTask.get(5, TimeUnit.SECONDS)
            );

            assertSame(
                    transaction,
                    secondTask.get(5, TimeUnit.SECONDS)
            );

        } finally {
            releaseTask.countDown();
        }
    }
}
