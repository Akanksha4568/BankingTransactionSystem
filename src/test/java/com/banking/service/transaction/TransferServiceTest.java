
package com.banking.service.transaction;

import com.banking.model.BankTransaction;
import com.banking.repository.AccountRepository;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.DuplicateTransactionException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TransferServiceTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long testCustomerId;
    private Long senderAccountId;

    @BeforeEach
    void setUp() {

        testCustomerId = jdbcTemplate.queryForObject(
                "INSERT INTO customer (full_name, phone, address) " +
                        "VALUES (?, ?, ?) RETURNING customer_id",
                Long.class,
                "Transfer Test Customer",
                "T" + System.currentTimeMillis(),
                "Test Address"
        );

        senderAccountId = jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, balance, currency, status) " +
                        "VALUES (?, ?, 'SAVINGS', 10000.00, 'INR', 'ACTIVE') " +
                        "RETURNING account_id",
                Long.class,
                testCustomerId,
                "S" + System.nanoTime()
        );
    }

    private Long createReceiverAccount(String currency) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO account " +
                        "(customer_id, account_number, account_type, balance, currency, status) " +
                        "VALUES (?, ?, 'SAVINGS', 0.00, ?, 'ACTIVE') " +
                        "RETURNING account_id",
                Long.class,
                testCustomerId,
                "T" + System.nanoTime(),
                currency
        );
    }

    @Test
    void shouldTransferMoneySuccessfully() {

        Long receiverAccountId = createReceiverAccount("INR");

        BankTransaction transaction = transferService.transfer(
                senderAccountId,
                receiverAccountId,
                new BigDecimal("1000.00"),
                "TRANSFER-TEST-" + System.nanoTime(),
                3L
        );

        assertEquals("TRANSFER", transaction.getTransactionType());
        assertEquals("SUCCESS", transaction.getStatus());
        assertEquals(new BigDecimal("1000.00"), transaction.getAmount());

        BigDecimal senderBalance =
                accountRepository.findById(senderAccountId).get().getBalance();

        BigDecimal receiverBalance =
                accountRepository.findById(receiverAccountId).get().getBalance();

        assertEquals(new BigDecimal("9000.00"), senderBalance);
        assertEquals(new BigDecimal("1000.00"), receiverBalance);
    }

    @Test
    void shouldRejectTransferWhenBalanceIsInsufficient() {

        Long receiverAccountId = createReceiverAccount("INR");

        assertThrows(InsufficientBalanceException.class, () ->
                transferService.transfer(
                        senderAccountId,
                        receiverAccountId,
                        new BigDecimal("20000.00"),
                        "TRANSFER-TEST-002",
                        3L
                )
        );

        BigDecimal senderBalance =
                accountRepository.findById(senderAccountId).get().getBalance();

        BigDecimal receiverBalance =
                accountRepository.findById(receiverAccountId).get().getBalance();

        assertEquals(new BigDecimal("10000.00"), senderBalance);
        assertEquals(new BigDecimal("0.00"), receiverBalance);
    }

    @Test
    void shouldRejectTransferToSameAccount() {

        assertThrows(IllegalArgumentException.class, () ->
                transferService.transfer(
                        senderAccountId,
                        senderAccountId,
                        new BigDecimal("500.00"),
                        "TRANSFER-TEST-003",
                        3L
                )
        );

        BigDecimal balance =
                accountRepository.findById(senderAccountId).get().getBalance();

        assertEquals(new BigDecimal("10000.00"), balance);
    }

    @Test
    void shouldNotProcessSameTransferTwice() {

        Long receiverAccountId = createReceiverAccount("INR");

        BankTransaction firstTransaction = transferService.transfer(
                senderAccountId,
                receiverAccountId,
                new BigDecimal("1000.00"),
                "TRANSFER-TEST-004",
                3L
        );

        BankTransaction secondTransaction = transferService.transfer(
                senderAccountId,
                receiverAccountId,
                new BigDecimal("1000.00"),
                "TRANSFER-TEST-004",
                3L
        );

        assertEquals(
                firstTransaction.getTransactionId(),
                secondTransaction.getTransactionId()
        );

        BigDecimal senderBalance =
                accountRepository.findById(senderAccountId).get().getBalance();

        BigDecimal receiverBalance =
                accountRepository.findById(receiverAccountId).get().getBalance();

        assertEquals(new BigDecimal("9000.00"), senderBalance);
        assertEquals(new BigDecimal("1000.00"), receiverBalance);
    }

    @Test
    void shouldRejectSameKeyWithDifferentTransferAmount() {

        Long receiverAccountId = createReceiverAccount("INR");

        transferService.transfer(
                senderAccountId,
                receiverAccountId,
                new BigDecimal("1000.00"),
                "TRANSFER-TEST-005",
                3L
        );

        assertThrows(DuplicateTransactionException.class, () ->
                transferService.transfer(
                        senderAccountId,
                        receiverAccountId,
                        new BigDecimal("2000.00"),
                        "TRANSFER-TEST-005",
                        3L
                )
        );

        BigDecimal senderBalance =
                accountRepository.findById(senderAccountId).get().getBalance();

        assertEquals(new BigDecimal("9000.00"), senderBalance);
    }

    @Test
    void shouldRejectTransferBetweenDifferentCurrencies() {

        Long receiverAccountId = createReceiverAccount("USD");

        assertThrows(IllegalArgumentException.class, () ->
                transferService.transfer(
                        senderAccountId,
                        receiverAccountId,
                        new BigDecimal("1000.00"),
                        "TRANSFER-CURRENCY-TEST",
                        3L
                )
        );

        assertEquals(
                new BigDecimal("10000.00"),
                accountRepository.findById(senderAccountId)
                        .orElseThrow(() ->
                                new IllegalStateException("Account not found."))
                        .getBalance()
        );
    }
}
