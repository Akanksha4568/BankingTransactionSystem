
package com.banking.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class KycSubmissionAccessRepository {

    private final JdbcTemplate jdbcTemplate;

    public KycSubmissionAccessRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(
            Long customerId,
            String tokenHash,
            LocalDateTime expiresAt,
            String accountType) {

        String sql = "INSERT INTO kyc_submission_access " +
                "(customer_id, token_hash, expires_at, account_type) " +
                "VALUES (?, ?, ?, ?) " +
                "ON CONFLICT (customer_id) DO UPDATE SET " +
                "token_hash = EXCLUDED.token_hash, " +
                "expires_at = EXCLUDED.expires_at, " +
                "account_type = EXCLUDED.account_type, " +
                "used_at = NULL";

        jdbcTemplate.update(
                sql,
                customerId,
                tokenHash,
                expiresAt,
                accountType
        );
    }

    public Optional<String> consumeTokenAndGetAccountType(
            String tokenHash) {

        String sql = "UPDATE kyc_submission_access " +
                "SET used_at = CURRENT_TIMESTAMP " +
                "WHERE token_hash = ? " +
                "AND expires_at > CURRENT_TIMESTAMP " +
                "AND used_at IS NULL " +
                "RETURNING account_type";

        List<String> accountTypes = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString("account_type"),
                tokenHash
        );

        return accountTypes.stream().findFirst();
    }

    public Optional<com.banking.model.KycSubmissionAccessDetails>
    consumeTokenAndGetDetails(String tokenHash) {

        String sql = "UPDATE kyc_submission_access " +
                "SET used_at = CURRENT_TIMESTAMP " +
                "WHERE token_hash = ? " +
                "AND expires_at > CURRENT_TIMESTAMP " +
                "AND used_at IS NULL " +
                "RETURNING customer_id, account_type";

        List<com.banking.model.KycSubmissionAccessDetails> records =
                jdbcTemplate.query(
                        sql,
                        (rs, rowNum) ->
                                new com.banking.model.KycSubmissionAccessDetails(
                                        rs.getLong("customer_id"),
                                        rs.getString("account_type")
                                ),
                        tokenHash
                );

        return records.stream().findFirst();
    }

    public Optional<Long> consumeToken(String tokenHash) {

        String sql = "UPDATE kyc_submission_access " +
                "SET used_at = CURRENT_TIMESTAMP " +
                "WHERE token_hash = ? " +
                "AND expires_at > CURRENT_TIMESTAMP " +
                "AND used_at IS NULL " +
                "RETURNING customer_id";

        List<Long> customerIds = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("customer_id"),
                tokenHash
        );

        return customerIds.stream().findFirst();
    }
}
