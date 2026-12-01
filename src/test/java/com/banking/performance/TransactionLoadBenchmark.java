
package com.banking.performance;

import com.banking.model.Account;
import com.banking.model.AppUser;
import com.banking.model.BankTransaction;
import com.banking.model.Customer;
import com.banking.repository.AccountRepository;
import com.banking.repository.AppUserRepository;
import com.banking.repository.BankTransactionRepository;
import com.banking.repository.CustomerRepository;
import com.banking.service.batch.BoundedTransactionProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class TransactionLoadBenchmark {

    private static final int TOTAL_TRANSACTIONS = 50_000;
    private static final int TOTAL_ACCOUNTS = 10;
    private static final int BATCH_SIZE = 500;

    private static final BigDecimal DEPOSIT_AMOUNT =
            new BigDecimal("1.00");

    @Autowired
    private BoundedTransactionProcessor processor;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BankTransactionRepository transactionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String runPrefix;
    private Long benchmarkUserId;
    private Long benchmarkCustomerId;

    private final List<Long> benchmarkAccountIds = new ArrayList<>();

    @BeforeEach
    void createBenchmarkData() {

        runPrefix = "BENCHMARK-" +
                UUID.randomUUID().toString().replace("-", "");

        // Create a dedicated benchmark user.
        AppUser user = new AppUser();
        user.setUsername(runPrefix);
        user.setEmail(runPrefix + "@benchmark.local");
        user.setPasswordHash("benchmark-only-not-for-login");
        user.setRole("USER");
        user.setActive(true);

        benchmarkUserId = appUserRepository.save(user);

        // Create a dedicated customer.
        Customer customer = new Customer();
        customer.setUserId(benchmarkUserId);
        customer.setFullName("Benchmark Test Customer");
        customer.setPhone(runPrefix.substring(10, 24));
        customer.setAddress("Benchmark Test Data");

        Customer savedCustomer = customerRepository.save(customer);
        benchmarkCustomerId = savedCustomer.getCustomerId();

        // Create 10 independent accounts.
        for (int i = 0; i < TOTAL_ACCOUNTS; i++) {

            Account account = new Account();

            account.setCustomerId(benchmarkCustomerId);
            account.setAccountNumber(
                    "BM" + runPrefix.substring(10, 22) +
                            String.format("%02d", i)
            );
            account.setAccountType("SAVINGS");
            account.setBalance(BigDecimal.ZERO);
            account.setCurrency("INR");
            account.setStatus("ACTIVE");

            Account savedAccount = accountRepository.save(account);

            benchmarkAccountIds.add(savedAccount.getAccountId());
        }

        System.out.println("Benchmark test data created.");
        System.out.println("Benchmark user ID: " + benchmarkUserId);
        System.out.println("Benchmark customer ID: " + benchmarkCustomerId);
        System.out.println("Benchmark accounts: " + benchmarkAccountIds);
    }

    @Test
    void shouldProcess50000RealDatabaseTransactions() {

        System.out.println(
                "Configured worker threads: " + processor.getPoolSize()
        );
        long startTime = System.nanoTime();

        int successfulTransactions = 0;
        int failedTransactions = 0;

        String firstFailure = null;

        for (int start = 0;
             start < TOTAL_TRANSACTIONS;
             start += BATCH_SIZE) {

            int end = Math.min(
                    start + BATCH_SIZE,
                    TOTAL_TRANSACTIONS
            );

            List<CompletableFuture<BankTransaction>> batch =
                    new ArrayList<>(BATCH_SIZE);

            // Submit a bounded batch of real deposits.
            for (int i = start; i < end; i++) {

                Long accountId = benchmarkAccountIds.get(
                        i % TOTAL_ACCOUNTS
                );

                String idempotencyKey =
                        runPrefix + "-" + i;

                CompletableFuture<BankTransaction> future =
                        processor.submitDeposit(
                                accountId,
                                DEPOSIT_AMOUNT,
                                idempotencyKey,
                                benchmarkUserId
                        );

                batch.add(future);
            }

            // Wait until every task in this batch has completed.
            CompletableFuture.allOf(
                    batch.toArray(new CompletableFuture<?>[0])
            ).handle((result, exception) -> null).join();

            // Count successful and failed operations.
            for (CompletableFuture<BankTransaction> future : batch) {

                try {
                    BankTransaction transaction = future.join();

                    if (transaction != null &&
                            "SUCCESS".equals(transaction.getStatus())) {

                        successfulTransactions++;

                    } else {
                        failedTransactions++;
                    }

                } catch (CompletionException exception) {

                    failedTransactions++;

                    if (firstFailure == null) {
                        firstFailure = String.valueOf(
                                exception.getCause()
                        );
                    }
                }
            }

            if (end % 10_000 == 0) {
                System.out.println(
                        "Processed submissions: " + end +
                                " | Successful: " + successfulTransactions +
                                " | Failed: " + failedTransactions
                );
            }
        }

        long endTime = System.nanoTime();

        double totalSeconds =
                (endTime - startTime) / 1_000_000_000.0;

        double throughput =
                successfulTransactions / totalSeconds;

        Integer databaseTransactionCount =
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bank_transaction " +
                                "WHERE idempotency_key LIKE ?",
                        Integer.class,
                        runPrefix + "-%"
                );

        Integer successfulDatabaseCount =
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bank_transaction " +
                                "WHERE idempotency_key LIKE ? " +
                                "AND status = 'SUCCESS'",
                        Integer.class,
                        runPrefix + "-%"
                );

        Integer auditRecordCount =
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM transaction_audit ta " +
                                "JOIN bank_transaction bt " +
                                "ON ta.transaction_id = bt.transaction_id " +
                                "WHERE bt.idempotency_key LIKE ?",
                        Integer.class,
                        runPrefix + "-%"
                );

        System.out.println("\n========== BENCHMARK RESULTS ==========");
        System.out.println("Submitted transactions: " + TOTAL_TRANSACTIONS);
        System.out.println("Successful transactions: " + successfulTransactions);
        System.out.println("Failed transactions: " + failedTransactions);
        System.out.println("Database transaction rows: " +
                databaseTransactionCount);
        System.out.println("Successful database rows: " +
                successfulDatabaseCount);
        System.out.println("Database audit records: " + auditRecordCount);
        System.out.printf("Execution time: %.2f seconds%n", totalSeconds);
        System.out.printf("Throughput: %.2f transactions/second%n",
                throughput);

        if (firstFailure != null) {
            System.out.println("First failure: " + firstFailure);
        }

        // Verify all 50,000 deposits were successful.
        assertEquals(
                TOTAL_TRANSACTIONS,
                successfulTransactions,
                "Some transactions failed. First failure: " + firstFailure
        );

        assertEquals(
                TOTAL_TRANSACTIONS,
                databaseTransactionCount
        );

        assertEquals(
                TOTAL_TRANSACTIONS,
                successfulDatabaseCount
        );

        assertEquals(
                TOTAL_TRANSACTIONS,
                auditRecordCount,
                "Every successful transaction should have one audit record."
        );

        // Each of the 10 accounts should receive 5,000 deposits.
        BigDecimal expectedBalance =
                new BigDecimal("5000.00");

        for (Long accountId : benchmarkAccountIds) {

            Optional<Account> optionalAccount =
                    accountRepository.findById(accountId);

            assertTrue(
                    optionalAccount.isPresent(),
                    "Benchmark account not found: " + accountId
            );

            Account account = optionalAccount.get();
            assertNotNull(account.getBalance());

            assertEquals(
                    0,
                    expectedBalance.compareTo(account.getBalance()),
                    "Incorrect final balance for account " + accountId
            );
        }

        System.out.println(
                "All 10 benchmark accounts have the expected balances."
        );

        System.out.println("=======================================\n");
    }

    @AfterEach
    void cleanUpBenchmarkData() {

        if (runPrefix == null) {
            return;
        }

        String pattern = runPrefix + "-%";

        // Delete child records before their parent transactions.
        jdbcTemplate.update(
                "DELETE FROM failed_transaction " +
                        "WHERE transaction_id IN (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key LIKE ?)",
                pattern
        );

        jdbcTemplate.update(
                "DELETE FROM transaction_audit " +
                        "WHERE transaction_id IN (" +
                        "SELECT transaction_id FROM bank_transaction " +
                        "WHERE idempotency_key LIKE ?)",
                pattern
        );

        jdbcTemplate.update(
                "DELETE FROM bank_transaction " +
                        "WHERE idempotency_key LIKE ?",
                pattern
        );

        // Delete only the dedicated benchmark accounts and user.
        if (benchmarkCustomerId != null) {
            jdbcTemplate.update(
                    "DELETE FROM account WHERE customer_id = ?",
                    benchmarkCustomerId
            );

            jdbcTemplate.update(
                    "DELETE FROM customer WHERE customer_id = ?",
                    benchmarkCustomerId
            );
        }

        if (benchmarkUserId != null) {
            jdbcTemplate.update(
                    "DELETE FROM app_user WHERE user_id = ?",
                    benchmarkUserId
            );
        }

        System.out.println("Benchmark test data cleanup completed.");
    }
}
