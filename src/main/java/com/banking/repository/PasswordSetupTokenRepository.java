
package com.banking.repository;

import com.banking.model.PasswordSetupToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PasswordSetupTokenRepository {

    private final JdbcTemplate jdbcTemplate;

    public PasswordSetupTokenRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<PasswordSetupToken> rowMapper =
            (rs, rowNum) -> {
                PasswordSetupToken token = new PasswordSetupToken();

                token.setTokenId(rs.getLong("token_id"));
                token.setUserId(rs.getLong("user_id"));
                token.setTokenHash(rs.getString("token_hash"));
                token.setExpiresAt(
                        rs.getTimestamp("expires_at").toLocalDateTime());
                token.setAttempts(rs.getInt("attempts"));
                token.setCreatedAt(
                        rs.getTimestamp("created_at").toLocalDateTime());

                return token;
            };

    public void save(PasswordSetupToken token) {

        String sql = "INSERT INTO password_setup_token (user_id, token_hash, expires_at) VALUES (?, ?, ?) ON CONFLICT (user_id) DO UPDATE SET token_hash = EXCLUDED.token_hash, expires_at = EXCLUDED.expires_at, attempts = 0, created_at = CURRENT_TIMESTAMP ";

        jdbcTemplate.update(
                sql,
                token.getUserId(),
                token.getTokenHash(),
                token.getExpiresAt()
        );
    }

    public Optional<PasswordSetupToken> findByUserIdForUpdate(Long userId) {

        String sql = "SELECT * FROM password_setup_token WHERE user_id = ? FOR UPDATE ";

        List<PasswordSetupToken> results =
                jdbcTemplate.query(sql, rowMapper, userId);

        return results.stream().findFirst();
    }

    public int incrementAttempts(Long tokenId) {

        String sql = "UPDATE password_setup_token SET attempts = attempts + 1 WHERE token_id = ? ";

        return jdbcTemplate.update(sql, tokenId);
    }

    public void deleteByUserId(Long userId) {

        String sql = "DELETE FROM password_setup_token WHERE user_id = ? ";

        jdbcTemplate.update(sql, userId);
    }
}
