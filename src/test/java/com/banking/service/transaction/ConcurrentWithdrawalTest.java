
package com.banking.service.transaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ConcurrentWithdrawalTest {

    @Autowired
    private WithdrawalService withdrawalService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long testAccountId;

    @BeforeEach
    void createTestAccount() {

        customerId = jdbcTemplate.queryForObject(
                "INSERT INTO customer (full_name, phone, address) " +
                        "VALUES (?, ?, ?) RETURNING customer_id",
                Long.class,
                "Concurrent Withdrawal Test",
                "C" + System.currentTimeMillis(),
                "Test Address"
        );

        String accountNumber =
                "C" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 15);

        testAccountId = jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, balance, currency, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?) RETURNING account_id",
                Long.class,
                customerId,
                accountNumber,
                "SAVINGS",
                new BigDecimal("10000.00"),
                "INR",
                "ACTIVE"
        );
    }

    @AfterEach
    void cleanUp() {

        if (testAccountId != null) {

            jdbcTemplate.update(
                    "DELETE FROM transaction_audit " +
                            "WHERE transaction_id IN " +
                            "(SELECT transaction_id FROM bank_transaction " +
                            "WHERE from_account_id = ? OR to_account_id = ?)",
                    testAccountId, testAccountId
            );

            jdbcTemplate.update(
                    "DELETE FROM failed_transaction " +
                            "WHERE transaction_id IN " +
                            "(SELECT transaction_id FROM bank_transaction " +
                            "WHERE from_account_id = ? OR to_account_id = ?)",
                    testAccountId, testAccountId
            );

            jdbcTemplate.update(
                    "DELETE FROM bank_transaction " +
                            "WHERE from_account_id = ? OR to_account_id = ?",
                    testAccountId, testAccountId
            );

            jdbcTemplate.update(
                    "DELETE FROM account WHERE account_id = ?",
                    testAccountId
            );
        }

        if (customerId != null) {
            jdbcTemplate.update(
                    "DELETE FROM customer WHERE customer_id = ?",
                    customerId
            );
        }
    }

    @Test
    void shouldPreventNegativeBalanceDuringConcurrentWithdrawals()
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startSignal = new CountDownLatch(1);

        try {
            Future<Boolean> withdrawalOne = executor.submit(() -> {
                startSignal.await();

                try {
                    withdrawalService.withdraw(
                            testAccountId,
                            new BigDecimal("7000.00"),
                            "CONCURRENT-WITH-7000-" + testAccountId,
                            3L
                    );
                    return true;
                } catch (RuntimeException exception) {
                    return false;
                }
            });

            Future<Boolean> withdrawalTwo = executor.submit(() -> {
                startSignal.await();

                try {
                    withdrawalService.withdraw(
                            testAccountId,
                            new BigDecimal("5000.00"),
                            "CONCURRENT-WITH-5000-" + testAccountId,
                            3L
                    );
                    return true;
                } catch (RuntimeException exception) {
                    return false;
                }
            });

            startSignal.countDown();

            boolean firstSucceeded = withdrawalOne.get();
            boolean secondSucceeded = withdrawalTwo.get();

            int successCount = 0;

            if (firstSucceeded) {
                successCount++;
            }

            if (secondSucceeded) {
                successCount++;
            }

            BigDecimal finalBalance = jdbcTemplate.queryForObject(
                    "SELECT balance FROM account WHERE account_id = ?",
                    BigDecimal.class,
                    testAccountId
            );

            assertEquals(1, successCount);
            assertTrue(finalBalance.compareTo(BigDecimal.ZERO) >= 0);

            assertTrue(
                    finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                            || finalBalance.compareTo(new BigDecimal("5000.00")) == 0
            );

        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldProcessSameIdempotencyKeyOnlyOnceDuringConcurrentWithdrawals()
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startSignal = new CountDownLatch(1);

        String idempotencyKey = "SAME-KEY-" + testAccountId;
        BigDecimal withdrawalAmount = new BigDecimal("1000.00");

        try {
            Future<Boolean> withdrawalOne = executor.submit(() -> {
                startSignal.await();

                try {
                    withdrawalService.withdraw(
                            testAccountId,
                            withdrawalAmount,
                            idempotencyKey,
                            3L
                    );
                    return true;
                } catch (RuntimeException exception) {
                    return false;
                }
            });

            Future<Boolean> withdrawalTwo = executor.submit(() -> {
                startSignal.await();

                try {
                    withdrawalService.withdraw(
                            testAccountId,
                            withdrawalAmount,
                            idempotencyKey,
                            3L
                    );
                    return true;
                } catch (RuntimeException exception) {
                    return false;
                }
            });

            startSignal.countDown();

            assertTrue(withdrawalOne.get());
            assertTrue(withdrawalTwo.get());

            BigDecimal finalBalance = jdbcTemplate.queryForObject(
                    "SELECT balance FROM account WHERE account_id = ?",
                    BigDecimal.class,
                    testAccountId
            );

            Integer transactionCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM bank_transaction WHERE idempotency_key = ?",
                    Integer.class,
                    idempotencyKey
            );

            assertEquals(1, transactionCount);
            assertEquals(
                    0,
                    finalBalance.compareTo(new BigDecimal("9000.00"))
            );

        } finally {
            executor.shutdownNow();
        }
    }
}
