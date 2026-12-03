
package com.banking.repository;

import com.banking.model.AccountApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import com.banking.dto.response.AdminApplicationResponse;

import java.util.List;
import java.util.Optional;

@Repository
public class AccountApplicationRepository {

    private final JdbcTemplate jdbcTemplate;

    public AccountApplicationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsPendingApplication(
            Long customerId,
            String accountType) {

        String sql = "SELECT EXISTS ( SELECT 1 FROM account_application WHERE customer_id = ? AND account_type = ? AND status IN ('PENDING', 'UNDER_REVIEW')) ";

        Boolean exists = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                customerId,
                accountType
        );

        return Boolean.TRUE.equals(exists);
    }

    public Long save(AccountApplication application) {

        String sql = "INSERT INTO account_application (customer_id, account_type, status) VALUES (?, ?, 'PENDING') RETURNING application_id ";

        return jdbcTemplate.queryForObject(
                sql,
                Long.class,
                application.getCustomerId(),
                application.getAccountType()
        );
    }

    public Optional<AccountApplication> findByIdForUpdate(Long applicationId) {

        String sql = "SELECT * FROM account_application WHERE application_id = ? FOR UPDATE ";

        List<AccountApplication> applications = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    AccountApplication application = new AccountApplication();

                    application.setApplicationId(
                            rs.getLong("application_id"));
                    application.setCustomerId(
                            rs.getLong("customer_id"));
                    application.setAccountType(
                            rs.getString("account_type"));
                    application.setStatus(
                            rs.getString("status"));

                    long reviewerId = rs.getLong("reviewed_by");
                    if (!rs.wasNull()) {
                        application.setReviewedBy(reviewerId);
                    }

                    application.setRejectionReason(
                            rs.getString("rejection_reason"));

                    application.setSubmittedAt(
                            rs.getTimestamp("submitted_at").toLocalDateTime());

                    if (rs.getTimestamp("reviewed_at") != null) {
                        application.setReviewedAt(
                                rs.getTimestamp("reviewed_at").toLocalDateTime());
                    }

                    return application;
                },
                applicationId
        );

        if (applications.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(applications.get(0));
    }

    public List<AccountApplication> findByCustomerId(Long customerId) {

        String sql = "SELECT * FROM account_application WHERE customer_id = ? ORDER BY submitted_at DESC ";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            AccountApplication application = new AccountApplication();

            application.setApplicationId(rs.getLong("application_id"));
            application.setCustomerId(rs.getLong("customer_id"));
            application.setAccountType(rs.getString("account_type"));
            application.setStatus(rs.getString("status"));
            application.setRejectionReason(rs.getString("rejection_reason"));
            application.setSubmittedAt(
                    rs.getTimestamp("submitted_at").toLocalDateTime());

            return application;
        }, customerId);
    }

    public List<AccountApplication> findPendingApplications() {

        String sql = "SELECT * FROM account_application WHERE status = 'PENDING' ORDER BY submitted_at ASC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            AccountApplication application = new AccountApplication();

            application.setApplicationId(rs.getLong("application_id"));
            application.setCustomerId(rs.getLong("customer_id"));
            application.setAccountType(rs.getString("account_type"));
            application.setStatus(rs.getString("status"));
            application.setSubmittedAt(
                    rs.getTimestamp("submitted_at").toLocalDateTime());

            return application;
        });
    }

    public int approve(
            Long applicationId,
            Long adminUserId) {

        String sql = "UPDATE account_application SET status = 'APPROVED', reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE application_id = ? AND status IN ('PENDING', 'UNDER_REVIEW') ";

        return jdbcTemplate.update(sql, adminUserId, applicationId);
    }

    public int reject(
            Long applicationId,
            Long adminUserId,
            String rejectionReason) {

        String sql = "UPDATE account_application SET status = 'REJECTED', reviewed_by = ?, rejection_reason = ?, reviewed_at = CURRENT_TIMESTAMP WHERE application_id = ? AND status IN ('PENDING', 'UNDER_REVIEW') ";

        return jdbcTemplate.update(
                sql,
                adminUserId,
                rejectionReason,
                applicationId
        );
    }

    public List<AdminApplicationResponse> findAllApplicationsForAdmin() {

        String sql =
                "SELECT aa.application_id, aa.customer_id, " +
                        "c.full_name, c.phone, c.address, " +
                        "u.username, u.email, " +
                        "aa.account_type, aa.status, aa.reviewed_by, " +
                        "aa.rejection_reason, aa.submitted_at, aa.reviewed_at " +
                        "FROM account_application aa " +
                        "JOIN customer c ON aa.customer_id = c.customer_id " +
                        "JOIN app_user u ON c.user_id = u.user_id " +
                        "ORDER BY aa.submitted_at DESC";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            AdminApplicationResponse response =
                    new AdminApplicationResponse();

            response.setApplicationId(rs.getLong("application_id"));
            response.setCustomerId(rs.getLong("customer_id"));
            response.setFullName(rs.getString("full_name"));
            response.setPhone(rs.getString("phone"));
            response.setAddress(rs.getString("address"));
            response.setUsername(rs.getString("username"));
            response.setEmail(rs.getString("email"));
            response.setAccountType(rs.getString("account_type"));
            response.setStatus(rs.getString("status"));

            long reviewerId = rs.getLong("reviewed_by");

            if (!rs.wasNull()) {
                response.setReviewedBy(reviewerId);
            }

            response.setRejectionReason(
                    rs.getString("rejection_reason"));

            if (rs.getTimestamp("submitted_at") != null) {
                response.setSubmittedAt(
                        rs.getTimestamp("submitted_at").toLocalDateTime());
            }

            if (rs.getTimestamp("reviewed_at") != null) {
                response.setReviewedAt(
                        rs.getTimestamp("reviewed_at").toLocalDateTime());
            }

            return response;
        });
    }

    public Optional<Long> findExistingOnboardingApplication(
            Long customerId,
            String accountType) {

        String sql = "SELECT application_id FROM account_application " +
                "WHERE customer_id = ? AND account_type = ? " +
                "AND status IN ('PENDING', 'UNDER_REVIEW', 'APPROVED') " +
                "ORDER BY submitted_at DESC LIMIT 1";

        List<Long> ids = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getLong("application_id"),
                customerId,
                accountType
        );

        return ids.isEmpty() ? Optional.empty() : Optional.of(ids.get(0));
    }

}
