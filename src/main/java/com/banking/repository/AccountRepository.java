
package com.banking.repository;

import com.banking.model.Account;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Handles database operations related to bank accounts.
 *
 * <p>Uses Spring JdbcTemplate to execute parameterized SQL queries
 * for account retrieval, creation, balance updates, and ownership checks.</p>
 */
@Repository
public class AccountRepository {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Maps database account records to Account model objects.
     */
    private final RowMapper<Account> accountRowMapper = (rs, rowNum) -> {
        Account account = new Account();

        account.setAccountId(rs.getLong("account_id"));
        account.setCustomerId(rs.getLong("customer_id"));
        account.setAccountNumber(rs.getString("account_number"));
        account.setAccountType(rs.getString("account_type"));
        account.setBalance(rs.getBigDecimal("balance"));
        account.setCurrency(rs.getString("currency"));
        account.setStatus(rs.getString("status"));
        account.setCreatedAt(
                rs.getTimestamp("created_at").toLocalDateTime()
        );

        return account;
    };

    /**
     * Creates the repository with the configured JdbcTemplate.
     *
     * @param jdbcTemplate Spring JDBC template for database operations
     */
    public AccountRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Finds an account using its unique account ID.
     *
     * @param accountId ID of the account to retrieve
     * @return an Optional containing the account if found
     */
    public Optional<Account> findById(Long accountId) {
        String sql = "SELECT * FROM account WHERE account_id = ?";

        List<Account> accounts = jdbcTemplate.query(
                sql,
                accountRowMapper,
                accountId
        );

        return accounts.stream().findFirst();
    }

    /**
     * Retrieves an account and acquires a database row-level lock.
     *
     * <p>The PostgreSQL FOR UPDATE clause prevents other transactions
     * from modifying the selected account row until the current
     * transaction completes.</p>
     *
     * @param accountId ID of the account to lock
     * @return an Optional containing the locked account if found
     */
    public Optional<Account> findByIdForUpdate(Long accountId) {
        String sql = "SELECT * FROM account WHERE account_id = ? FOR UPDATE";

        List<Account> accounts =
                jdbcTemplate.query(sql, accountRowMapper, accountId);

        return accounts.stream().findFirst();
    }

    /**
     * Finds an account using its account number.
     *
     * @param accountNumber unique account number
     * @return an Optional containing the account if found
     */
    public Optional<Account> findByAccountNumber(String accountNumber) {
        String sql = "SELECT * FROM account WHERE account_number = ?";

        List<Account> accounts = jdbcTemplate.query(
                sql,
                accountRowMapper,
                accountNumber
        );

        return accounts.stream().findFirst();
    }

    /**
     * Inserts a new bank account into the database.
     *
     * @param account account details to save
     * @return the saved account with its generated database ID
     */
    public Account save(Account account) {
        String sql = "INSERT INTO account (customer_id, account_number, account_type, balance, currency, status) VALUES (?, ?, ?, ?, ?, ?) RETURNING account_id";

        Long accountId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                account.getCustomerId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus()
        );

        account.setAccountId(accountId);

        return account;
    }

    /**
     * Adds the specified amount to an active account's balance.
     *
     * @param accountId ID of the account to credit
     * @param amount amount to add
     * @return number of database rows updated
     */
    public int creditAccountBalance(Long accountId, BigDecimal amount) {
        String sql = "UPDATE account " +
                "SET balance = balance + ? " +
                "WHERE account_id = ? AND status = 'ACTIVE'";

        return jdbcTemplate.update(sql, amount, accountId);
    }

    /**
     * Deducts an amount from an active account when sufficient
     * balance is available.
     *
     * <p>The balance condition in the SQL statement prevents the
     * account balance from becoming negative during concurrent updates.</p>
     *
     * @param accountId ID of the account to debit
     * @param amount amount to deduct
     * @return number of database rows updated
     */
    public int debitAccountBalance(Long accountId, BigDecimal amount) {
        String sql = "UPDATE account " +
                "SET balance = balance - ? " +
                "WHERE account_id = ? " +
                "AND status = 'ACTIVE' " +
                "AND balance >= ?";

        return jdbcTemplate.update(sql, amount, accountId, amount);
    }

    /**
     * Checks whether an account belongs to a particular customer.
     *
     * @param accountId ID of the account
     * @param customerId ID of the customer
     * @return true if the account belongs to the customer; otherwise false
     */
    public boolean belongsToCustomer(Long accountId, Long customerId) {
        String sql = "SELECT EXISTS (" +
                "SELECT 1 FROM account " +
                "WHERE account_id = ? AND customer_id = ?" +
                ")";

        Boolean exists = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                accountId,
                customerId
        );

        return Boolean.TRUE.equals(exists);
    }

    /**
     * Retrieves all accounts belonging to a customer.
     *
     * @param customerId ID of the customer
     * @return list of the customer's accounts
     */
    public List<Account> findAllByCustomerId(Long customerId) {
        String sql = "SELECT * FROM account WHERE customer_id = ? ORDER BY account_id";

        return jdbcTemplate.query(
                sql,
                accountRowMapper,
                customerId
        );
    }

    /**
     * Retrieves only active accounts belonging to a customer.
     *
     * @param customerId ID of the customer
     * @return list of active customer accounts
     */
    public List<Account> findActiveAccountsByCustomerId(Long customerId) {
        String sql = "SELECT * FROM account " +
                "WHERE customer_id = ? " +
                "AND status = 'ACTIVE' " +
                "ORDER BY account_id";

        return jdbcTemplate.query(
                sql,
                accountRowMapper,
                customerId
        );
    }

    /**
     * Retrieves all bank accounts in account ID order.
     *
     * @return list of all bank accounts
     */
    public List<Account> findAllAccounts() {
        String sql = "SELECT * FROM account ORDER BY account_id";

        return jdbcTemplate.query(
                sql,
                accountRowMapper
        );
    }
}
