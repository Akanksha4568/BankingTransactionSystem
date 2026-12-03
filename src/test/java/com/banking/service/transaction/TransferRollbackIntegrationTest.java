
package com.banking.service.transaction;

import com.banking.repository.AccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TransferRollbackIntegrationTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long senderAccountId;
    private Long receiverAccountId;

    private final String idempotencyKey =
            "ROLLBACK-TEST-" + UUID.randomUUID();

    private final String constraintName =
            "ck_rollback_test_" +
                    UUID.randomUUID().toString().replace("-", "");

    @BeforeEach
    void setUp() {

        String testPhone = String.valueOf(
                6000000000L + (System.nanoTime() % 999999999L)
        );

        customerId = jdbcTemplate.queryForObject(
                "INSERT INTO customer (full_name, phone, address) " +
                        "VALUES (?, ?, ?) RETURNING customer_id",
                Long.class,
                "Rollback Test Customer",
                testPhone,
                "Rollback Test Address"
        );

        senderAccountId = createAccount(
                "R" + System.nanoTime(),
                new BigDecimal("10000.00")
        );

        receiverAccountId = createAccount(
                "R" + System.nanoTime(),
                BigDecimal.ZERO
        );
    }

    private Long createAccount(String accountNumber, BigDecimal balance) {

        return jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, " +
                        "balance, currency, status) " +
                        "VALUES (?, ?, 'SAVINGS', ?, 'INR', 'ACTIVE') " +
                        "RETURNING account_id",
                Long.class,
                customerId,
                accountNumber,
                balance
        );
    }

    @Test
    void shouldRollbackEntireTransferWhenReceiverCreditFails() {

        // Allow the receiver to start at zero, but reject any increase.
        jdbcTemplate.execute(
                "ALTER TABLE account ADD CONSTRAINT " +
                        constraintName +
                        " CHECK (account_id <> " + receiverAccountId +
                        " OR balance <= 0)"
        );

        try {

            assertThrows(DataAccessException.class, () ->
                    transferService.transfer(
                            senderAccountId,
                            receiverAccountId,
                            new BigDecimal("1000.00"),
                            idempotencyKey,
                            3L
                    )
            );

        } finally {

            jdbcTemplate.execute(
                    "ALTER TABLE account DROP CONSTRAINT IF EXISTS " +
                            constraintName
            );
        }

        // Sender debit must have been rolled back.
        BigDecimal senderBalance =
                accountRepository.findById(senderAccountId).get().getBalance();

        BigDecimal receiverBalance =
                accountRepository.findById(receiverAccountId).get().getBalance();

        assertEquals(
                0,
                new BigDecimal("10000.00").compareTo(senderBalance)
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(receiverBalance)
        );

        // The pending transaction must also have been rolled back.
        Integer transactionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bank_transaction " +
                        "WHERE idempotency_key = ?",
                Integer.class,
                idempotencyKey
        );

        assertEquals(0, transactionCount);

        // No success audit record should remain.
        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM transaction_audit " +
                        "WHERE action = 'TRANSFER_SUCCESS' " +
                        "AND transaction_id IN (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?)",
                Integer.class,
                idempotencyKey
        );

        assertEquals(0, auditCount);
    }

    @AfterEach
    void cleanUp() {

        jdbcTemplate.execute(
                "ALTER TABLE account DROP CONSTRAINT IF EXISTS " +
                        constraintName
        );

        jdbcTemplate.update(
                "DELETE FROM transaction_audit " +
                        "WHERE transaction_id IN (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key = ?)",
                idempotencyKey
        );

        jdbcTemplate.update(
                "DELETE FROM bank_transaction WHERE idempotency_key = ?",
                idempotencyKey
        );

        if (senderAccountId != null) {
            jdbcTemplate.update(
                    "DELETE FROM account WHERE account_id = ?",
                    senderAccountId
            );
        }

        if (receiverAccountId != null) {
            jdbcTemplate.update(
                    "DELETE FROM account WHERE account_id = ?",
                    receiverAccountId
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
