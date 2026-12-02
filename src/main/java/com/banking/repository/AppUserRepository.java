
package com.banking.repository;

import com.banking.model.AppUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class AppUserRepository {

    private final JdbcTemplate jdbcTemplate;

    public AppUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<AppUser> appUserRowMapper = (rs, rowNum) -> {
        AppUser user = new AppUser();

        user.setUserId(rs.getLong("user_id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setTransactionPinHash(rs.getString("transaction_pin_hash"));
        user.setRole(rs.getString("role"));
        user.setActive(rs.getBoolean("is_active"));

        user.setMustChangePassword(
                rs.getBoolean("must_change_password")
        );

        user.setTemporaryPasswordUsed(
                rs.getBoolean("temporary_password_used")
        );

        Timestamp temporaryExpiry =
                rs.getTimestamp("temporary_password_expires_at");

        user.setTemporaryPasswordExpiresAt(
                temporaryExpiry == null
                        ? null
                        : temporaryExpiry.toLocalDateTime()
        );

        Timestamp createdAt = rs.getTimestamp("created_at");

        user.setCreatedAt(
                createdAt == null ? null : createdAt.toLocalDateTime()
        );

        return user;
    };

    public Optional<AppUser> findByUsername(String username) {
        String sql = "SELECT * FROM app_user WHERE username = ?";

        List<AppUser> users = jdbcTemplate.query(
                sql, appUserRowMapper, username
        );

        return users.stream().findFirst();
    }

    public Optional<AppUser> findByEmail(String email) {
        String sql = "SELECT * FROM app_user WHERE email = ?";

        List<AppUser> users = jdbcTemplate.query(
                sql, appUserRowMapper, email
        );

        return users.stream().findFirst();
    }

    public boolean existsByUsername(String username) {
        String sql = "SELECT EXISTS(SELECT 1 FROM app_user WHERE username = ?)";

        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject(sql, Boolean.class, username)
        );
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT EXISTS(SELECT 1 FROM app_user WHERE email = ?)";

        return Boolean.TRUE.equals(
                jdbcTemplate.queryForObject(sql, Boolean.class, email)
        );
    }

    public Long save(AppUser user) {
        String sql = "INSERT INTO app_user " +
                "(username, email, password_hash, role, is_active, " +
                "must_change_password, temporary_password_expires_at) " +
                "VALUES (?, ?, ?, ?, ?, FALSE, NULL) " +
                "RETURNING user_id";

        return jdbcTemplate.queryForObject(
                sql,
                Long.class,
                user.getUsername(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole(),
                user.isActive()
        );
    }

    public void setTemporaryPassword(
            Long userId,
            String passwordHash,
            java.time.LocalDateTime expiresAt) {

        String sql = "UPDATE app_user SET password_hash = ?, " +
                "must_change_password = TRUE, " +
                "temporary_password_expires_at = ?, " +
                "temporary_password_used = FALSE, " +
                "is_active = TRUE WHERE user_id = ?";

        jdbcTemplate.update(
                sql,
                passwordHash,
                Timestamp.valueOf(expiresAt),
                userId
        );
    }

    public boolean claimTemporaryPasswordLogin(Long userId) {
        String sql = "UPDATE app_user " +
                "SET temporary_password_used = TRUE " +
                "WHERE user_id = ? " +
                "AND must_change_password = TRUE " +
                "AND temporary_password_used = FALSE " +
                "AND temporary_password_expires_at > CURRENT_TIMESTAMP";

        int updatedRows = jdbcTemplate.update(sql, userId);

        return updatedRows == 1;
    }

    public void updatePasswordAndActivate(Long userId, String passwordHash) {
        String sql = "UPDATE app_user SET password_hash = ?, " +
                "is_active = TRUE, " +
                "must_change_password = FALSE, " +
                "temporary_password_expires_at = NULL, " +
                "temporary_password_used = FALSE " +
                "WHERE user_id = ?";

        jdbcTemplate.update(sql, passwordHash, userId);
    }

    public Optional<AppUser> findById(Long userId) {
        String sql = "SELECT * FROM app_user WHERE user_id = ?";

        List<AppUser> users = jdbcTemplate.query(
                sql, appUserRowMapper, userId
        );

        return users.stream().findFirst();
    }

    public boolean setTransactionPinIfAbsent(
            Long userId,
            String pinHash) {

        String sql = "UPDATE app_user " +
                "SET transaction_pin_hash = ? " +
                "WHERE user_id = ? " +
                "AND transaction_pin_hash IS NULL";

        return jdbcTemplate.update(sql, pinHash, userId) == 1;
    }

    public void updateTransactionPin(
            Long userId,
            String pinHash) {

        String sql = "UPDATE app_user " +
                "SET transaction_pin_hash = ? " +
                "WHERE user_id = ?";

        jdbcTemplate.update(sql, pinHash, userId);
    }
}
