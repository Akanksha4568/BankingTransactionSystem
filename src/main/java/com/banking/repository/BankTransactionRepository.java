
package com.banking.repository;

import com.banking.model.BankTransaction;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Handles database operations for banking transactions.
 *
 * <p>Provides methods to save transactions, prevent duplicate requests
 * using idempotency keys, update transaction statuses, and retrieve
 * transaction history for customers and administrators.</p>
 */
@Repository
public class BankTransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Creates the repository with the configured JdbcTemplate.
     *
     * @param jdbcTemplate Spring JDBC template for database operations
     */
    public BankTransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Maps database transaction records to BankTransaction objects.
     */
    private final RowMapper<BankTransaction> transactionRowMapper =
            (rs, rowNum) -> {

                BankTransaction transaction = new BankTransaction();

                transaction.setTransactionId(
                        rs.getLong("transaction_id")
                );
                transaction.setIdempotencyKey(
                        rs.getString("idempotency_key")
                );
                transaction.setFromAccountId(
                        rs.getObject("from_account_id", Long.class)
                );
                transaction.setToAccountId(
                        rs.getObject("to_account_id", Long.class)
                );
                transaction.setTransactionType(
                        rs.getString("transaction_type")
                );
                transaction.setAmount(
                        rs.getBigDecimal("amount")
                );
                transaction.setStatus(
                        rs.getString("status")
                );
                transaction.setDescription(
                        rs.getString("description")
                );
                transaction.setCreatedAt(
                        rs.getTimestamp("created_at").toLocalDateTime()
                );

                return transaction;
            };

    /**
     * Finds a transaction using its unique transaction ID.
     *
     * @param transactionId ID of the transaction
     * @return an Optional containing the transaction if found
     */
    public Optional<BankTransaction> findById(Long transactionId) {

        String sql = "SELECT * FROM bank_transaction WHERE transaction_id = ?";

        List<BankTransaction> transactions = jdbcTemplate.query(
                sql, transactionRowMapper, transactionId
        );

        return transactions.stream().findFirst();
    }

    /**
     * Finds an existing transaction using its idempotency key.
     *
     * <p>This lookup helps identify previously processed requests
     * and prevents the same request from creating another transaction.</p>
     *
     * @param idempotencyKey unique key associated with the request
     * @return an Optional containing the matching transaction if found
     */
    public Optional<BankTransaction> findByIdempotencyKey(
            String idempotencyKey) {

        String sql = "SELECT * FROM bank_transaction WHERE idempotency_key = ?";

        List<BankTransaction> transactions = jdbcTemplate.query(
                sql, transactionRowMapper, idempotencyKey
        );

        return transactions.stream().findFirst();
    }

    /**
     * Inserts a new transaction into the database.
     *
     * @param transaction transaction details to save
     * @return generated transaction ID
     */
    public Long save(BankTransaction transaction) {

        String sql = "INSERT INTO bank_transaction " +
                "(idempotency_key, from_account_id, to_account_id, " +
                "transaction_type, amount, status, description) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "RETURNING transaction_id";

        return jdbcTemplate.queryForObject(
                sql,
                Long.class,
                transaction.getIdempotencyKey(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription()
        );
    }

    /**
     * Attempts to insert a transaction only if its idempotency key
     * has not already been used.
     *
     * <p>PostgreSQL's ON CONFLICT clause prevents duplicate inserts
     * when multiple requests use the same unique idempotency key.</p>
     *
     * @param transaction transaction details to insert
     * @return an Optional containing the new transaction ID if inserted;
     *         otherwise an empty Optional
     */
    public Optional<Long> saveIfAbsent(BankTransaction transaction) {

        String sql = "INSERT INTO bank_transaction " +
                "(idempotency_key, from_account_id, to_account_id, " +
                "transaction_type, amount, status, description) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (idempotency_key) DO NOTHING " +
                "RETURNING transaction_id";

        List<Long> transactionIds = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("transaction_id"),
                transaction.getIdempotencyKey(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription()
        );

        return transactionIds.stream().findFirst();
    }

    /**
     * Updates a transaction status only when its current status is PENDING.
     *
     * @param transactionId ID of the transaction to update
     * @param status new transaction status
     * @return number of database rows updated
     */
    public int updateStatus(Long transactionId, String status) {

        String sql = "UPDATE bank_transaction " +
                "SET status = ? " +
                "WHERE transaction_id = ? " +
                "AND status = 'PENDING'";

        return jdbcTemplate.update(sql, status, transactionId);
    }

    /**
     * Retrieves incoming and outgoing transactions for an account.
     *
     * <p>Supports optional filtering by transaction type and status,
     * along with pagination. Results are ordered newest first.</p>
     *
     * @param accountId account whose transaction history is requested
     * @param limit maximum number of records to retrieve
     * @param offset number of records to skip
     * @param transactionType optional transaction type filter
     * @param status optional transaction status filter
     * @return matching transactions for the requested page
     */
    public List<BankTransaction> findTransactionsByAccountId(
            Long accountId,
            int limit,
            int offset,
            String transactionType,
            String status) {

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM bank_transaction " +
                        "WHERE (from_account_id = ? OR to_account_id = ?)"
        );

        List<Object> parameters = new ArrayList<>();

        parameters.add(accountId);
        parameters.add(accountId);

        if (transactionType != null && !transactionType.trim().isEmpty()) {
            sql.append(" AND transaction_type = ?");
            parameters.add(transactionType);
        }

        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND status = ?");
            parameters.add(status);
        }

        sql.append(" ORDER BY created_at DESC, transaction_id DESC");
        sql.append(" LIMIT ? OFFSET ?");

        parameters.add(limit);
        parameters.add(offset);

        return jdbcTemplate.query(
                sql.toString(),
                transactionRowMapper,
                parameters.toArray()
        );
    }

    /**
     * Counts transactions matching an account's history filters.
     *
     * <p>Used to calculate the total number of pages in paginated
     * transaction history.</p>
     *
     * @param accountId account whose transactions are counted
     * @param transactionType optional transaction type filter
     * @param status optional transaction status filter
     * @return total number of matching transactions
     */
    public int countTransactionsByAccountId(
            Long accountId,
            String transactionType,
            String status) {

        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM bank_transaction " +
                        "WHERE (from_account_id = ? OR to_account_id = ?)"
        );

        List<Object> parameters = new ArrayList<>();

        parameters.add(accountId);
        parameters.add(accountId);

        if (transactionType != null && !transactionType.trim().isEmpty()) {
            sql.append(" AND transaction_type = ?");
            parameters.add(transactionType);
        }

        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND status = ?");
            parameters.add(status);
        }

        Integer count = jdbcTemplate.queryForObject(
                sql.toString(),
                Integer.class,
                parameters.toArray()
        );

        return count != null ? count : 0;
    }

    /**
     * Retrieves all transactions for administrator monitoring.
     *
     * @return all transactions ordered from newest to oldest
     */
    public List<BankTransaction> findAllTransactions() {

        String sql = "SELECT * FROM bank_transaction " +
                "ORDER BY created_at DESC, transaction_id DESC";

        return jdbcTemplate.query(
                sql,
                transactionRowMapper
        );
    }
}
