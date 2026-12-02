
package com.banking.repository;

import com.banking.model.RegistrationVerification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class RegistrationVerificationRepository {

    private final JdbcTemplate jdbcTemplate;

    public RegistrationVerificationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<RegistrationVerification> rowMapper =
            (rs, rowNum) -> {
                RegistrationVerification verification =
                        new RegistrationVerification();

                verification.setVerificationId(
                        rs.getLong("verification_id"));
                verification.setUsername(rs.getString("username"));
                verification.setEmail(rs.getString("email"));
                verification.setFullName(rs.getString("full_name"));
                verification.setPhone(rs.getString("phone"));
                verification.setAddress(rs.getString("address"));
                verification.setAccountType(rs.getString("account_type"));
                verification.setOtpHash(rs.getString("otp_hash"));
                verification.setExpiresAt(
                        rs.getTimestamp("expires_at").toLocalDateTime());
                verification.setAttempts(rs.getInt("attempts"));
                verification.setCreatedAt(
                        rs.getTimestamp("created_at").toLocalDateTime());

                return verification;
            };

    public void save(RegistrationVerification verification) {

        String sql = "INSERT INTO registration_verification (username, email, full_name, phone, address, account_type, otp_hash, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) ";

        jdbcTemplate.update(
                sql,
                verification.getUsername(),
                verification.getEmail(),
                verification.getFullName(),
                verification.getPhone(),
                verification.getAddress(),
                verification.getAccountType(),
                verification.getOtpHash(),
                verification.getExpiresAt()
        );
    }

    public Optional<RegistrationVerification> findByEmail(String email) {

        String sql = "SELECT * FROM registration_verification WHERE email = ? ";

        List<RegistrationVerification> results =
                jdbcTemplate.query(sql, rowMapper, email);

        return results.stream().findFirst();
    }

    public int incrementAttempts(Long verificationId) {

        String sql = "UPDATE registration_verification SET attempts = attempts + 1 WHERE verification_id = ? ";

        return jdbcTemplate.update(sql, verificationId);
    }

    public void deleteByEmail(String email) {

        String sql = "DELETE FROM registration_verification WHERE email = ? ";

        jdbcTemplate.update(sql, email);
    }

    public void deleteExpired() {

        String sql = "DELETE FROM registration_verification WHERE expires_at < CURRENT_TIMESTAMP ";

        jdbcTemplate.update(sql);
    }
}
