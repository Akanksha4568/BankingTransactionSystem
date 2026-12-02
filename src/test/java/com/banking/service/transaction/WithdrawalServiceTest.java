
package com.banking.service.transaction;

import com.banking.model.BankTransaction;
import com.banking.exception.InvalidTransactionException;
import com.banking.exception.DuplicateTransactionException;
import com.banking.exception.InsufficientBalanceException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class WithdrawalServiceTest {

    @Autowired
    private WithdrawalService withdrawalService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long testCustomerId;
    private Long testAccountId;

    @BeforeEach
    void setUp() {

        testCustomerId = jdbcTemplate.queryForObject(
                "INSERT INTO customer (full_name, phone, address) " +
                        "VALUES (?, ?, ?) RETURNING customer_id",
                Long.class,
                "Withdrawal Test Customer",
                "W" + System.currentTimeMillis(),
                "Test Address"
        );

        testAccountId = jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, balance, currency, status) " +
                        "VALUES (?, ?, 'SAVINGS', 10000.00, 'INR', 'ACTIVE') " +
                        "RETURNING account_id",
                Long.class,
                testCustomerId,
                "W" + System.nanoTime()
        );
    }

    @Test
    void shouldWithdrawAmountSuccessfully() {

        BankTransaction transaction = withdrawalService.withdraw(
                testAccountId,
                new BigDecimal("500.00"),
                "TEST-WITH-001",
                3L
        );

        assertNotNull(transaction);
        assertEquals("SUCCESS", transaction.getStatus());

        BigDecimal updatedBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM account WHERE account_id = ?",
                BigDecimal.class,
                testAccountId
        );

        assertEquals(
                0,
                new BigDecimal("9500.00").compareTo(updatedBalance)
        );
    }

    @Test
    void shouldNotProcessSameWithdrawalTwice() {

        BankTransaction firstTransaction = withdrawalService.withdraw(
                testAccountId,
                new BigDecimal("500.00"),
                "TEST-DUP-WITH-001",
                3L
        );

        BankTransaction secondTransaction = withdrawalService.withdraw(
                testAccountId,
                new BigDecimal("500.00"),
                "TEST-DUP-WITH-001",
                3L
        );

        assertEquals(
                firstTransaction.getTransactionId(),
                secondTransaction.getTransactionId()
        );

        BigDecimal updatedBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM account WHERE account_id = ?",
                BigDecimal.class,
                testAccountId
        );

        assertEquals(
                0,
                new BigDecimal("9500.00").compareTo(updatedBalance)
        );
    }

    @Test
    void shouldRejectSameKeyWithDifferentAmount() {

        withdrawalService.withdraw(
                testAccountId,
                new BigDecimal("500.00"),
                "TEST-KEY-MISMATCH-001",
                3L
        );

        assertThrows(
                DuplicateTransactionException.class,
                () -> withdrawalService.withdraw(
                        testAccountId,
                        new BigDecimal("1000.00"),
                        "TEST-KEY-MISMATCH-001",
                        3L
                )
        );
    }

    @Test
    void shouldRejectWithdrawalWhenBalanceIsInsufficient() {

        assertThrows(
                InsufficientBalanceException.class,
                () -> withdrawalService.withdraw(
                        testAccountId,
                        new BigDecimal("15000.00"),
                        "TEST-INSUFFICIENT-001",
                        3L
                )
        );

        BigDecimal updatedBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM account WHERE account_id = ?",
                BigDecimal.class,
                testAccountId
        );

        assertEquals(
                0,
                new BigDecimal("10000.00").compareTo(updatedBalance)
        );
    }

    @Test
    void shouldRejectWithdrawalFromInactiveAccount() {

        jdbcTemplate.update(
                "UPDATE account SET status = 'FROZEN' WHERE account_id = ?",
                testAccountId
        );

        assertThrows(
                InvalidTransactionException.class,
                () -> withdrawalService.withdraw(
                        testAccountId,
                        new BigDecimal("500.00"),
                        "TEST-FROZEN-001",
                        3L
                )
        );

        BigDecimal balance = jdbcTemplate.queryForObject(
                "SELECT balance FROM account WHERE account_id = ?",
                BigDecimal.class,
                testAccountId
        );

        assertEquals(
                0,
                new BigDecimal("10000.00").compareTo(balance)
        );
    }
}
