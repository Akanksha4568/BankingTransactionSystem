
package com.banking.repository;

import com.banking.model.CustomerKyc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CustomerKycRepository {

    private final JdbcTemplate jdbcTemplate;

    public CustomerKycRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<CustomerKyc> kycRowMapper = (rs, rowNum) -> {
        CustomerKyc kyc = new CustomerKyc();

        kyc.setKycId(rs.getLong("kyc_id"));
        kyc.setCustomerId(rs.getLong("customer_id"));
        kyc.setDateOfBirth(rs.getDate("date_of_birth").toLocalDate());
        kyc.setOccupation(rs.getString("occupation"));
        kyc.setCity(rs.getString("city"));
        kyc.setState(rs.getString("state"));
        kyc.setPinCode(rs.getString("pin_code"));
        kyc.setDocumentType(rs.getString("document_type"));
        kyc.setDocumentNumber(rs.getString("document_number"));
        kyc.setIdentityDocumentPath(rs.getString("identity_document_path"));
        kyc.setAddressDocumentPath(rs.getString("address_document_path"));
        kyc.setKycStatus(rs.getString("kyc_status"));
        kyc.setAdminRemarks(rs.getString("admin_remarks"));
        kyc.setVerifiedBy(rs.getObject("verified_by", Long.class));

        if (rs.getTimestamp("submitted_at") != null) {
            kyc.setSubmittedAt(
                    rs.getTimestamp("submitted_at").toLocalDateTime()
            );
        }

        if (rs.getTimestamp("verified_at") != null) {
            kyc.setVerifiedAt(
                    rs.getTimestamp("verified_at").toLocalDateTime()
            );
        }

        return kyc;
    };

    public CustomerKyc save(CustomerKyc kyc) {

        String sql = "INSERT INTO customer_kyc ( customer_id, date_of_birth, occupation, city, state, pin_code, document_type, document_number, identity_document_path, address_document_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING kyc_id ";

        Long kycId = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                kyc.getCustomerId(),
                kyc.getDateOfBirth(),
                kyc.getOccupation(),
                kyc.getCity(),
                kyc.getState(),
                kyc.getPinCode(),
                kyc.getDocumentType(),
                kyc.getDocumentNumber(),
                kyc.getIdentityDocumentPath(),
                kyc.getAddressDocumentPath()
        );

        kyc.setKycId(kycId);
        kyc.setKycStatus("PENDING");

        return kyc;
    }

    public Optional<CustomerKyc> findByCustomerId(Long customerId) {

        String sql = "SELECT * FROM customer_kyc WHERE customer_id = ? ";

        List<CustomerKyc> records = jdbcTemplate.query(
                sql,
                kycRowMapper,
                customerId
        );

        return records.stream().findFirst();
    }

    public Optional<CustomerKyc> findById(Long kycId) {

        String sql = "SELECT * FROM customer_kyc WHERE kyc_id = ? ";

        List<CustomerKyc> records = jdbcTemplate.query(
                sql,
                kycRowMapper,
                kycId
        );

        return records.stream().findFirst();
    }

    public List<CustomerKyc> findPendingKyc() {

        String sql = "SELECT * FROM customer_kyc WHERE kyc_status = 'PENDING' ORDER BY submitted_at ";

        return jdbcTemplate.query(sql, kycRowMapper);
    }


    public List<CustomerKyc> findAllKyc() {

        String sql = "SELECT * FROM customer_kyc ORDER BY submitted_at DESC ";

        return jdbcTemplate.query(sql, kycRowMapper);
    }

    public int updateKycStatus(
            Long kycId,
            String status,
            Long adminUserId,
            String remarks) {

        String sql = "UPDATE customer_kyc SET kyc_status = ?, verified_by = ?, admin_remarks = ?, verified_at = CURRENT_TIMESTAMP WHERE kyc_id = ? AND kyc_status = 'PENDING' " ;

        return jdbcTemplate.update(
                sql,
                status,
                adminUserId,
                remarks,
                kycId
        );
    }
}
