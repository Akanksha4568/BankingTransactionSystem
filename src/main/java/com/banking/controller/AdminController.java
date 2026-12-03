
package com.banking.controller;

import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.FailedTransaction;
import com.banking.repository.FailedTransactionRepository;
import com.banking.service.AccountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.banking.model.AccountApplication;
import com.banking.model.AppUser;
import com.banking.repository.AccountApplicationRepository;
import com.banking.repository.AppUserRepository;
import com.banking.service.AccountApplicationService;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import java.util.HashMap;

import java.util.List;
import com.banking.model.BankTransaction;
import com.banking.repository.BankTransactionRepository;
import com.banking.model.TransactionAudit;
import com.banking.repository.TransactionAuditRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;

import com.banking.service.KycDocumentStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import com.banking.model.CustomerKyc;
import com.banking.repository.CustomerKycRepository;
import com.banking.repository.CustomerRepository;
import com.banking.service.EmailService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AccountService accountService;
    private final FailedTransactionRepository failedTransactionRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final TransactionAuditRepository transactionAuditRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AccountApplicationRepository accountApplicationRepository;
    private final AccountApplicationService accountApplicationService;
    private final AppUserRepository appUserRepository;
    private final CustomerKycRepository customerKycRepository;
    private final KycDocumentStorageService kycDocumentStorageService;
    private final CustomerRepository customerRepository;
    private final EmailService emailService;

    public AdminController(
            AccountService accountService,
            FailedTransactionRepository failedTransactionRepository,
            BankTransactionRepository bankTransactionRepository,
            TransactionAuditRepository transactionAuditRepository,
            JdbcTemplate jdbcTemplate,
            AccountApplicationRepository accountApplicationRepository,
            AccountApplicationService accountApplicationService,
            AppUserRepository appUserRepository,
            CustomerKycRepository customerKycRepository,
            KycDocumentStorageService kycDocumentStorageService,
            CustomerRepository customerRepository,
            EmailService emailService) {

        this.accountService = accountService;
        this.failedTransactionRepository = failedTransactionRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.transactionAuditRepository = transactionAuditRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.accountApplicationRepository = accountApplicationRepository;
        this.accountApplicationService = accountApplicationService;
        this.appUserRepository = appUserRepository;
        this.customerKycRepository = customerKycRepository;
        this.kycDocumentStorageService = kycDocumentStorageService;
        this.customerRepository = customerRepository;
        this.emailService = emailService;
    }

    @GetMapping("/accounts")
    public List<Account> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    @GetMapping("/customers")
    public List<Customer> getAllCustomers() {
        return accountService.getAllCustomers();
    }

    @GetMapping("/failed-transactions")
    public List<FailedTransaction> getAllFailedTransactions() {
        return failedTransactionRepository.findAll();
    }

    @GetMapping("/transactions")
    public List<BankTransaction> getAllTransactions() {
        return bankTransactionRepository.findAllTransactions();
    }

    @GetMapping("/audit-logs")
    public List<TransactionAudit> getAllAuditLogs() {
        return transactionAuditRepository.findAll();
    }

    @GetMapping("/statistics")
    public Map<String, Object> getDashboardStatistics() {

        Map<String, Object> statistics = new java.util.LinkedHashMap<>();

        statistics.put(
                "totalCustomers",
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM customer c " +
                                "INNER JOIN app_user u ON c.user_id = u.user_id " +
                                "WHERE u.role = 'USER'",
                        Long.class
                )
        );

        statistics.put(
                "totalAccounts",
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM account",
                        Long.class
                )
        );

        statistics.put(
                "totalTransactions",
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bank_transaction",
                        Long.class
                )
        );

        statistics.put(
                "successfulTransactions",
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bank_transaction WHERE status = 'SUCCESS'",
                        Long.class
                )
        );

        statistics.put(
                "failedTransactions",
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bank_transaction WHERE status = 'FAILED'",
                        Long.class
                )
        );

        statistics.put(
                "totalBalance",
                jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(balance), 0) FROM account",
                        java.math.BigDecimal.class
                )
        );

        return statistics;
    }


    @GetMapping("/applications/pending")
    public List<AccountApplication> getPendingApplications() {
        return accountApplicationRepository.findPendingApplications();
    }

    @PostMapping("/applications/{applicationId}/approve")
    public Account approveApplication(
            @PathVariable Long applicationId,
            Authentication authentication) {

        AppUser admin = appUserRepository.findByUsername(
                authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Admin user not found."
        ));

        return accountApplicationService.approveApplication(
                applicationId,
                admin.getUserId()
        );
    }

    @PostMapping("/applications/{applicationId}/reject")
    public Map<String, String> rejectApplication(
            @PathVariable Long applicationId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        AppUser admin = appUserRepository.findByUsername(
                authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Admin user not found."
        ));

        accountApplicationService.rejectApplication(
                applicationId,
                admin.getUserId(),
                request.get("rejectionReason")
        );

        Map<String, String> response = new HashMap<>();
        response.put("message", "Application rejected successfully.");
        response.put("status", "REJECTED");

        return response;
    }
    @GetMapping("/kyc/pending")
    public List<CustomerKyc> getPendingKyc() {
        return customerKycRepository.findPendingKyc();
    }
    @PostMapping("/kyc/{kycId}/verify")
    public Map<String, String> verifyKyc(
            @PathVariable Long kycId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        AppUser admin = appUserRepository.findByUsername(
                authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Admin user not found."
        ));

        int updated = customerKycRepository.updateKycStatus(
                kycId,
                "VERIFIED",
                admin.getUserId(),
                request.get("remarks")
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pending KYC application not found."
            );
        }

        CustomerKyc kyc = customerKycRepository.findById(kycId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "KYC application not found."
                ));

        Customer customer = customerRepository.findById(kyc.getCustomerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer profile not found."
                ));

        AppUser applicant = appUserRepository.findById(customer.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Applicant user not found."
                ));

        emailService.sendKycApprovedEmail(
                applicant.getEmail(),
                applicant.getUsername()
        );

        Map<String, String> response = new HashMap<>();
        response.put("message", "KYC verified successfully.");
        response.put("status", "VERIFIED");

        return response;
    }
    @PostMapping("/kyc/{kycId}/reject")
    public Map<String, String> rejectKyc(
            @PathVariable Long kycId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        String remarks = request.get("remarks");

        if (remarks == null || remarks.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rejection remarks are required."
            );
        }

        AppUser admin = appUserRepository.findByUsername(
                authentication.getName()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Admin user not found."
        ));

        int updated = customerKycRepository.updateKycStatus(
                kycId,
                "REJECTED",
                admin.getUserId(),
                remarks
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pending KYC application not found."
            );
        }

        Map<String, String> response = new HashMap<>();
        response.put("message", "KYC rejected successfully.");
        response.put("status", "REJECTED");

        return response;
    }
    @GetMapping("/kyc/{kycId}/documents/{documentType}")
    public ResponseEntity<Resource> viewKycDocument(
            @PathVariable Long kycId,
            @PathVariable String documentType) {

        CustomerKyc kyc = customerKycRepository.findById(kycId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "KYC application not found."
                ));

        String fileName;

        if ("identity".equalsIgnoreCase(documentType)) {
            fileName = kyc.getIdentityDocumentPath();
        } else if ("address".equalsIgnoreCase(documentType)) {
            fileName = kyc.getAddressDocumentPath();
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid document type."
            );
        }

        Resource resource = kycDocumentStorageService.loadDocument(fileName);

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;

        if (fileName.toLowerCase().endsWith(".pdf")) {
            mediaType = MediaType.APPLICATION_PDF;
        } else if (fileName.toLowerCase().endsWith(".png")) {
            mediaType = MediaType.IMAGE_PNG;
        } else if (fileName.toLowerCase().endsWith(".jpg")) {
            mediaType = MediaType.IMAGE_JPEG;
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + fileName + "\""
                )
                .body(resource);
    }
    @GetMapping("/reports/top-accounts")
    public List<Map<String, Object>> getTopAccountsByTransactionVolume() {

        String sql = "SELECT " +
                "a.account_id AS accountId, " +
                "a.account_number AS accountNumber, " +
                "c.full_name AS customerName, " +
                "COUNT(t.transaction_id) AS transactionCount " +
                "FROM account a " +
                "INNER JOIN customer c ON a.customer_id = c.customer_id " +
                "LEFT JOIN bank_transaction t " +
                "ON t.from_account_id = a.account_id " +
                "OR t.to_account_id = a.account_id " +
                "GROUP BY a.account_id, a.account_number, c.full_name " +
                "ORDER BY transactionCount DESC " +
                "LIMIT 10";

        return jdbcTemplate.queryForList(sql);
    }

    @GetMapping("/reports/failed-by-reason")
    public List<Map<String, Object>> getFailedTransactionsByReason() {

        String sql = "SELECT " +
                "COALESCE(NULLIF(TRIM(failure_reason), ''), 'Unknown') AS failureReason, " +
                "COUNT(*) AS transactionCount " +
                "FROM failed_transaction " +
                "GROUP BY COALESCE(NULLIF(TRIM(failure_reason), ''), 'Unknown') " +
                "ORDER BY transactionCount DESC";

        return jdbcTemplate.queryForList(sql);
    }

    @GetMapping("/reports/daily-amount-by-type")
    public List<Map<String, Object>> getDailyTransactionAmountByType() {

        String sql = "SELECT " +
                "CAST(created_at AS DATE) AS transactionDate, " +
                "transaction_type AS transactionType, " +
                "SUM(amount) AS totalAmount, " +
                "COUNT(*) AS transactionCount " +
                "FROM bank_transaction " +
                "WHERE status = 'SUCCESS' " +
                "GROUP BY CAST(created_at AS DATE), transaction_type " +
                "ORDER BY transactionDate DESC, transactionType";

        return jdbcTemplate.queryForList(sql);
    }
    @GetMapping("/reports/accounts-over-threshold")
    public List<Map<String, Object>> getAccountsOverTransactionThreshold(
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "5") int threshold) {

        if (threshold < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction threshold must be at least 1."
            );
        }

        String sql = "SELECT " +
                "a.account_id AS accountId, " +
                "a.account_number AS accountNumber, " +
                "c.full_name AS customerName, " +
                "COUNT(t.transaction_id) AS transactionCount " +
                "FROM account a " +
                "INNER JOIN customer c ON a.customer_id = c.customer_id " +
                "INNER JOIN bank_transaction t " +
                "ON t.from_account_id = a.account_id " +
                "OR t.to_account_id = a.account_id " +
                "GROUP BY a.account_id, a.account_number, c.full_name " +
                "HAVING COUNT(t.transaction_id) > ? " +
                "ORDER BY transactionCount DESC";

        return jdbcTemplate.queryForList(sql, threshold);
    }
    @GetMapping("/reports/customers/{customerId}/transactions")
    public List<Map<String, Object>> getCustomerTransactionHistory(
            @PathVariable Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid customer ID."
            );
        }
        String sql = "SELECT " +
                "t.transaction_id AS transactionId, " +
                "t.from_account_id AS fromAccountId, " +
                "t.to_account_id AS toAccountId, " +
                "t.transaction_type AS transactionType, " +
                "t.amount AS amount, " +
                "t.status AS status, " +
                "t.description AS description, " +
                "t.created_at AS createdAt " +
                "FROM bank_transaction t " +
                "WHERE t.from_account_id IN " +
                "(SELECT account_id FROM account WHERE customer_id = ?) " +
                "OR t.to_account_id IN " +
                "(SELECT account_id FROM account WHERE customer_id = ?) " +
                "ORDER BY t.created_at DESC";

        return jdbcTemplate.queryForList(sql, customerId, customerId);
    }
}
