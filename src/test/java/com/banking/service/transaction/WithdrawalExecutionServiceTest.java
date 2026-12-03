
package com.banking.service.transaction;

import com.banking.exception.InvalidTransactionException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class WithdrawalExecutionServiceTest {

    @Autowired
    private WithdrawalExecutionService withdrawalExecutionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long accountId;
    private String idempotencyKey;

    @BeforeEach
    void setUp() {

        idempotencyKey = "WFAIL-" + UUID.randomUUID();

        customerId = jdbcTemplate.queryForObject(
                "INSERT INTO customer (full_name, phone, address) " +
                        "VALUES (?, ?, ?) RETURNING customer_id",
                Long.class,
                "Withdrawal Execution Test",
                "E" + System.currentTimeMillis(),
                "Test Address"
        );

        String accountNumber =
                "W" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 15);

        accountId = jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, " +
                        "balance, currency, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?) " +
                        "RETURNING account_id",
                Long.class,
                customerId,
                accountNumber,
                "SAVINGS",
                new BigDecimal("10000.00"),
                "INR",
                "FROZEN"
        );
    }

    @Test
    void shouldRecordFailedWithdrawalWithoutChangingBalance() {

        assertThrows(InvalidTransactionException.class, () ->
                withdrawalExecutionService.executeWithdrawal(
                        accountId,
                        new BigDecimal("500.00"),
                        idempotencyKey,
                        3L
                )
        );

        BigDecimal balance = jdbcTemplate.queryForObject(
                "SELECT balance FROM account WHERE account_id = ?",
                BigDecimal.class,
                accountId
        );

        assertEquals(
                0,
                new BigDecimal("10000.00").compareTo(balance)
        );

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM bank_transaction " +
                        "WHERE idempotency_key = ?",
                String.class,
                idempotencyKey
        );

        assertEquals("FAILED", status);

        Integer failureCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM failed_transaction " +
                        "WHERE transaction_id = (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?)",
                Integer.class,
                idempotencyKey
        );

        assertEquals(1, failureCount);

        String failureReason = jdbcTemplate.queryForObject(
                "SELECT failure_reason FROM failed_transaction " +
                        "WHERE transaction_id = (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?)",
                String.class,
                idempotencyKey
        );

        assertEquals("Account is not active.", failureReason);

        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transaction_audit " +
                        "WHERE transaction_id = (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?) " +
                        "AND action = 'TRANSACTION_FAILED'",
                Integer.class,
                idempotencyKey
        );

        assertEquals(1, auditCount);

        String auditDetails = jdbcTemplate.queryForObject(
                "SELECT details FROM transaction_audit " +
                        "WHERE transaction_id = (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?) " +
                        "AND action = 'TRANSACTION_FAILED'",
                String.class,
                idempotencyKey
        );

        assertEquals("Account is not active.", auditDetails);
    }

    @AfterEach
    void cleanUp() {

        if (idempotencyKey != null) {

            jdbcTemplate.update(
                    "DELETE FROM transaction_audit " +
                            "WHERE transaction_id IN (" +
                            "SELECT transaction_id FROM bank_transaction " +
                            "WHERE idempotency_key = ?)",
                    idempotencyKey
            );

            jdbcTemplate.update(
                    "DELETE FROM failed_transaction " +
                            "WHERE transaction_id IN (" +
                            "SELECT transaction_id FROM bank_transaction " +
                            "WHERE idempotency_key = ?)",
                    idempotencyKey
            );

            jdbcTemplate.update(
                    "DELETE FROM bank_transaction WHERE idempotency_key = ?",
                    idempotencyKey
            );
        }

        if (accountId != null) {
            jdbcTemplate.update(
                    "DELETE FROM account WHERE account_id = ?",
                    accountId
            );
        }

        if (customerId != null) {
            jdbcTemplate.update(
                    "DELETE FROM customer WHERE customer_id = ?",
                    customerId
            );
        }
    }
}
