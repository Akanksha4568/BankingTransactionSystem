
package com.banking.service.transaction;

import com.banking.model.BankTransaction;
import com.banking.repository.AccountRepository;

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
class DepositServiceTest {

    @Autowired
    private DepositService depositService;

    @Autowired
    private AccountRepository accountRepository;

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
                "Deposit Test Customer",
                "D" + System.currentTimeMillis(),
                "Test Address"
        );

        testAccountId = jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, balance, currency, status) " +
                        "VALUES (?, ?, 'SAVINGS', 10000.00, 'INR', 'ACTIVE') " +
                        "RETURNING account_id",
                Long.class,
                testCustomerId,
                "D" + System.nanoTime()
        );
    }

    @Test
    void shouldDepositAmountSuccessfully() {

        BankTransaction transaction = depositService.deposit(
                testAccountId,
                new BigDecimal("500.00"),
                "TEST-DEP-001",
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
                new BigDecimal("10500.00").compareTo(updatedBalance)
        );
    }
}
