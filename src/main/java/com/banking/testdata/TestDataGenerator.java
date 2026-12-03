
package com.banking.testdata;

import com.banking.model.AppUser;
import com.banking.model.Customer;
import com.banking.model.Account;

import com.banking.repository.AppUserRepository;
import com.banking.repository.CustomerRepository;
import com.banking.repository.AccountRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@Profile("testdata")
@ConditionalOnProperty(
        name = "banking.testdata.enabled",
        havingValue = "true"
)
public class TestDataGenerator implements CommandLineRunner {

    private final PasswordEncoder passwordEncoder;
    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final SyntheticKycDocumentGenerator documentGenerator;
    private final JdbcTemplate jdbcTemplate;

    public TestDataGenerator(
            PasswordEncoder passwordEncoder,
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            SyntheticKycDocumentGenerator documentGenerator,
            JdbcTemplate jdbcTemplate) {

        this.passwordEncoder = passwordEncoder;
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.documentGenerator = documentGenerator;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {

        System.out.println("--------------------------------------");
        System.out.println("NORTHSTAR BANK TEST DATA GENERATOR");
        System.out.println("--------------------------------------");

        int createdUsers = 0;
        int createdCustomers = 0;

        for (TestUser testUser : getTestUsers()) {

            Optional<AppUser> usernameMatch =
                    appUserRepository.findByUsername(testUser.username);

            Optional<AppUser> emailMatch =
                    appUserRepository.findByEmail(testUser.email());

            Long userId;

            if (usernameMatch.isPresent() || emailMatch.isPresent()) {

                if (!usernameMatch.isPresent()
                        || !emailMatch.isPresent()
                        || !usernameMatch.get().getUserId()
                        .equals(emailMatch.get().getUserId())) {

                    System.out.println(
                            "Skipping conflicting test user: "
                                    + testUser.username
                    );

                    continue;
                }

                userId = usernameMatch.get().getUserId();

            } else {

                AppUser user = new AppUser();

                user.setUsername(testUser.username);
                user.setEmail(testUser.email());
                user.setPasswordHash(
                        passwordEncoder.encode(testUser.password)
                );
                user.setRole("USER");
                user.setActive(true);

                userId = appUserRepository.save(user);
                createdUsers++;
            }

            appUserRepository.setTransactionPinIfAbsent(
                    userId,
                    passwordEncoder.encode("1234")
            );

            Optional<Customer> existingCustomer =
                    customerRepository.findByUserId(userId);

            if (!existingCustomer.isPresent()) {

                Customer customer = new Customer();

                customer.setUserId(userId);
                customer.setFullName(testUser.fullName);
                customer.setPhone(testUser.phone);
                customer.setAddress(testUser.address());

                customerRepository.save(customer);
                createdCustomers++;
            }
        }

        int createdAccounts = seedAccounts();
        int createdKycRecords = seedKycRecords();
        int createdApplications = seedAccountApplications();
        int createdTransactions = seedTransactions();

        System.out.println("--------------------------------------");
        System.out.println("TEST DATA GENERATION SUMMARY");
        System.out.println("--------------------------------------");
        System.out.println("New test users: " + createdUsers);
        System.out.println("New customer profiles: " + createdCustomers);
        System.out.println("New test accounts: " + createdAccounts);
        System.out.println("New KYC records: " + createdKycRecords);
        System.out.println("New account applications: " + createdApplications);
        System.out.println("New transactions: " + createdTransactions);
        System.out.println("Existing matching records were reused.");
        System.out.println("--------------------------------------");
    }

    // --------------------------------------------------
    // ACCOUNT GENERATION
    // --------------------------------------------------

    private int seedAccounts() {

        int createdAccounts = 0;

        List<TestUser> users = getTestUsers();

        for (int i = 0; i < users.size(); i++) {

            TestUser testUser = users.get(i);

            Optional<AppUser> appUser =
                    appUserRepository.findByUsername(testUser.username);

            if (!appUser.isPresent()) {
                continue;
            }

            Optional<Customer> customer =
                    customerRepository.findByUserId(
                            appUser.get().getUserId()
                    );

            if (!customer.isPresent()) {
                continue;
            }

            Long customerId = customer.get().getCustomerId();

            int accountsForCustomer = i < 10 ? 2 : 1;

            for (int j = 1; j <= accountsForCustomer; j++) {

                int accountNumberIndex = (i * 2) + j;

                String accountNumber = String.format(
                        "NSBTEST%010d",
                        accountNumberIndex
                );

                Optional<Account> existingAccount =
                        accountRepository.findByAccountNumber(accountNumber);

                if (existingAccount.isPresent()) {
                    continue;
                }

                Account account = new Account();

                account.setCustomerId(customerId);
                account.setAccountNumber(accountNumber);

                if (j == 1) {
                    account.setAccountType("SAVINGS");
                } else {
                    account.setAccountType("CURRENT");
                }

                BigDecimal balance = new BigDecimal(
                        5000 + (i * 2500) + (j * 1000)
                );

                account.setBalance(balance);
                account.setCurrency("INR");

                if (i % 10 == 8) {
                    account.setStatus("FROZEN");
                } else if (i % 10 == 9) {
                    account.setStatus("CLOSED");
                } else {
                    account.setStatus("ACTIVE");
                }

                accountRepository.save(account);
                createdAccounts++;
            }
        }

        return createdAccounts;
    }

    // --------------------------------------------------
    // KYC GENERATION
    // --------------------------------------------------

    private int seedKycRecords() {

        int createdRecords = 0;

        List<TestUser> users = getTestUsers();

        String[] occupations = {
                "Software Engineer", "Teacher",
                "Business Owner", "Doctor",
                "Accountant", "Designer",
                "Student", "Manager"
        };

        String[] cities = {
                "Rajpura", "Chandigarh", "Patiala", "Ludhiana",
                "Delhi", "Jaipur", "Mumbai", "Pune"
        };

        String[] states = {
                "Punjab", "Punjab", "Punjab", "Punjab",
                "Delhi", "Rajasthan", "Maharashtra", "Maharashtra"
        };

        String[] documentTypes = {
                "PAN_CARD", "PASSPORT",
                "VOTER_ID", "DRIVING_LICENSE"
        };

        for (int i = 0; i < users.size(); i++) {

            TestUser testUser = users.get(i);

            Optional<AppUser> appUser =
                    appUserRepository.findByUsername(testUser.username);

            if (!appUser.isPresent()) {
                continue;
            }

            Optional<Customer> customer =
                    customerRepository.findByUserId(
                            appUser.get().getUserId()
                    );

            if (!customer.isPresent()) {
                continue;
            }

            Long customerId = customer.get().getCustomerId();

            Integer existingCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM customer_kyc WHERE customer_id = ?",
                    Integer.class,
                    customerId
            );

            if (existingCount != null && existingCount > 0) {
                continue;
            }

            LocalDate dateOfBirth = LocalDate.of(
                    1985 + (i % 18),
                    1 + (i % 12),
                    5 + (i % 20)
            );

            String occupation = occupations[i % occupations.length];
            String city = cities[i % cities.length];
            String state = states[i % states.length];

            String pinCode = String.format(
                    "%06d",
                    140001 + (i * 37)
            );

            String documentType =
                    documentTypes[i % documentTypes.length];

            String documentNumber = String.format(
                    "SAMPLE-%s-%04d",
                    documentType,
                    i + 1
            );

            String kycStatus;

            if (i < 8 || i >= 16) {
                kycStatus = "VERIFIED";
            } else if (i < 12) {
                kycStatus = "PENDING";
            } else {
                kycStatus = "REJECTED";
            }

            String adminRemarks = null;
            Long verifiedBy = null;
            LocalDateTime verifiedAt = null;

            if ("VERIFIED".equals(kycStatus)) {
                adminRemarks =
                        "Synthetic KYC record approved for testing.";
                verifiedBy = getTestAdminId();
                verifiedAt = LocalDateTime.now().minusDays(5 + i);
            }

            if ("REJECTED".equals(kycStatus)) {
                adminRemarks =
                        "Synthetic KYC record rejected for testing.";
                verifiedBy = getTestAdminId();
                verifiedAt = LocalDateTime.now().minusDays(3 + i);
            }

            String identityDocument =
                    documentGenerator.generateDocument(
                            testUser.fullName,
                            documentType,
                            documentNumber,
                            "IDENTITY PROOF"
                    );

            String addressDocument =
                    documentGenerator.generateDocument(
                            testUser.fullName,
                            "ADDRESS PROOF",
                            "SAMPLE-ADDRESS-" + (i + 1),
                            "ADDRESS PROOF"
                    );

            LocalDateTime submittedAt =
                    LocalDateTime.now().minusDays(10 + i);

            jdbcTemplate.update(
                    "INSERT INTO customer_kyc (" +
                            "customer_id, date_of_birth, occupation, " +
                            "city, state, pin_code, document_type, " +
                            "document_number, identity_document_path, " +
                            "address_document_path, kyc_status, " +
                            "admin_remarks, verified_by, submitted_at, verified_at" +
                            ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",

                    customerId,
                    dateOfBirth,
                    occupation,
                    city,
                    state,
                    pinCode,
                    documentType,
                    documentNumber,
                    identityDocument,
                    addressDocument,
                    kycStatus,
                    adminRemarks,
                    verifiedBy,
                    submittedAt,
                    verifiedAt
            );

            createdRecords++;
        }

        return createdRecords;
    }

    // --------------------------------------------------
    // ACCOUNT APPLICATION GENERATION
    // --------------------------------------------------

    private int seedAccountApplications() {

        int createdApplications = 0;

        Long adminId = getTestAdminId();

        // Six PENDING applications.
        // Four UNDER_REVIEW applications.
        // Four APPROVED applications.
        // Four REJECTED applications.

        int[] userIndexes = {
                0, 1, 8, 9, 10, 11,
                2, 3, 4, 5,
                6, 7, 16, 17,
                12, 13, 14, 15
        };

        String[] statuses = {
                "PENDING", "PENDING", "PENDING",
                "PENDING", "PENDING", "PENDING",
                "UNDER_REVIEW", "UNDER_REVIEW",
                "UNDER_REVIEW", "UNDER_REVIEW",
                "APPROVED", "APPROVED", "APPROVED", "APPROVED",
                "REJECTED", "REJECTED", "REJECTED", "REJECTED"
        };

        String[] accountTypes = {
                "CURRENT", "CURRENT",
                "SAVINGS", "SAVINGS", "SAVINGS", "SAVINGS",
                "CURRENT", "CURRENT", "CURRENT", "CURRENT",
                "SAVINGS", "SAVINGS", "SAVINGS", "SAVINGS",
                "SAVINGS", "SAVINGS", "SAVINGS", "SAVINGS"
        };

        String[] rejectionReasons = {
                null, null, null, null, null, null,
                null, null, null, null,
                null, null, null, null,
                "KYC documents could not be verified.",
                "Submitted identity document was rejected.",
                "Address proof is incomplete.",
                "Additional identity verification is required."
        };

        List<TestUser> users = getTestUsers();

        for (int i = 0; i < userIndexes.length; i++) {

            TestUser testUser = users.get(userIndexes[i]);

            List<Map<String, Object>> customerRows =
                    jdbcTemplate.queryForList(
                            "SELECT c.customer_id, k.kyc_status " +
                                    "FROM customer c " +
                                    "JOIN app_user u ON u.user_id = c.user_id " +
                                    "LEFT JOIN customer_kyc k " +
                                    "ON k.customer_id = c.customer_id " +
                                    "WHERE u.username = ?",
                            testUser.username
                    );

            if (customerRows.isEmpty()) {
                System.out.println(
                        "Skipping application: customer not found for "
                                + testUser.username
                );
                continue;
            }

            Map<String, Object> customerRow = customerRows.get(0);

            Long customerId =
                    ((Number) customerRow.get("customer_id")).longValue();

            String kycStatus =
                    (String) customerRow.get("kyc_status");

            String status = statuses[i];
            String accountType = accountTypes[i];
            String rejectionReason = rejectionReasons[i];

            if ("APPROVED".equals(status)
                    && !"VERIFIED".equals(kycStatus)) {

                System.out.println(
                        "Skipping approved application because KYC "
                                + "is not verified: " + testUser.username
                );
                continue;
            }

            Integer accountCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM account " +
                            "WHERE customer_id = ? AND account_type = ?",
                    Integer.class,
                    customerId,
                    accountType
            );

            if (accountCount == null || accountCount == 0) {
                System.out.println(
                        "Skipping application: matching account type "
                                + "not found for " + testUser.username
                );
                continue;
            }

            Integer existingCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM account_application " +
                            "WHERE customer_id = ? AND account_type = ?",
                    Integer.class,
                    customerId,
                    accountType
            );

            if (existingCount != null && existingCount > 0) {
                continue;
            }

            Long reviewedBy = null;
            LocalDateTime reviewedAt = null;

            if ("UNDER_REVIEW".equals(status)
                    || "APPROVED".equals(status)
                    || "REJECTED".equals(status)) {

                reviewedBy = adminId;
            }

            if ("APPROVED".equals(status)
                    || "REJECTED".equals(status)) {

                reviewedAt = LocalDateTime.now().minusDays(2 + i);
            }

            LocalDateTime submittedAt =
                    LocalDateTime.now().minusDays(5 + i);

            jdbcTemplate.update(
                    "INSERT INTO account_application (" +
                            "customer_id, account_type, status, " +
                            "reviewed_by, rejection_reason, " +
                            "submitted_at, reviewed_at" +
                            ") VALUES (?, ?, ?, ?, ?, ?, ?)",

                    customerId,
                    accountType,
                    status,
                    reviewedBy,
                    rejectionReason,
                    submittedAt,
                    reviewedAt
            );

            createdApplications++;
        }

        return createdApplications;
    }

    // --------------------------------------------------
    // TRANSACTION GENERATION
    // --------------------------------------------------

    private int seedTransactions() {

        int createdTransactions = 0;

        List<Map<String, Object>> activeAccounts =
                jdbcTemplate.queryForList(
                        "SELECT a.account_id, a.customer_id " +
                                "FROM account a " +
                                "WHERE a.account_number LIKE 'NSBTEST%' " +
                                "AND a.status = 'ACTIVE' " +
                                "ORDER BY a.account_id"
                );

        BigDecimal depositAmount = new BigDecimal("500.00");
        BigDecimal withdrawalAmount = new BigDecimal("200.00");
        BigDecimal transferAmount = new BigDecimal("100.00");
        BigDecimal failedAmount = new BigDecimal("999999.00");

        // Successful deposit, successful withdrawal
        // and failed withdrawal for every active test account.

        for (Map<String, Object> account : activeAccounts) {

            Long accountId = ((Number) account.get("account_id")).longValue();

            String depositKey = "NSB-TEST-DEP-" + accountId;

            if (createDeposit(
                    depositKey,
                    accountId,
                    depositAmount,
                    "Synthetic test deposit"
            )) {
                createdTransactions++;
            }

            String withdrawalKey = "NSB-TEST-WD-" + accountId;

            if (createWithdrawal(
                    withdrawalKey,
                    accountId,
                    withdrawalAmount,
                    "Synthetic test withdrawal"
            )) {
                createdTransactions++;
            }

            String failedKey = "NSB-TEST-FAIL-WD-" + accountId;

            if (createFailedTransaction(
                    failedKey,
                    accountId,
                    null,
                    "WITHDRAWAL",
                    failedAmount,
                    "Synthetic failed withdrawal: insufficient funds.",
                    "Synthetic test withdrawal failure"
            )) {
                createdTransactions++;
            }
        }

        // Successful transfers between different test customers.

        int successfulTransfers = 0;

        for (int i = 0;
             i < activeAccounts.size() && successfulTransfers < 10;
             i++) {

            Map<String, Object> source = activeAccounts.get(i);

            Map<String, Object> destination =
                    findDifferentCustomerAccount(activeAccounts, i);

            if (destination == null) {
                continue;
            }

            Long fromAccountId =
                    ((Number) source.get("account_id")).longValue();

            Long toAccountId =
                    ((Number) destination.get("account_id")).longValue();

            String transferKey =
                    "NSB-TEST-TRANSFER-" + fromAccountId + "-" + toAccountId;

            if (createTransfer(
                    transferKey,
                    fromAccountId,
                    toAccountId,
                    transferAmount
            )) {
                createdTransactions++;
            }

            successfulTransfers++;
        }

        // Failed transfers: no balance changes.

        int failedTransfers = 0;

        for (int i = 0;
             i < activeAccounts.size() && failedTransfers < 5;
             i++) {

            Map<String, Object> source = activeAccounts.get(i);

            Map<String, Object> destination =
                    findDifferentCustomerAccount(activeAccounts, i);

            if (destination == null) {
                continue;
            }

            Long fromAccountId =
                    ((Number) source.get("account_id")).longValue();

            Long toAccountId =
                    ((Number) destination.get("account_id")).longValue();

            String failureKey =
                    "NSB-TEST-FAIL-TRANSFER-"
                            + fromAccountId + "-" + toAccountId;

            if (createFailedTransaction(
                    failureKey,
                    fromAccountId,
                    toAccountId,
                    "TRANSFER",
                    failedAmount,
                    "Synthetic failed transfer: insufficient funds.",
                    "Synthetic test transfer failure"
            )) {
                createdTransactions++;
            }

            failedTransfers++;
        }

        return createdTransactions;
    }

    // --------------------------------------------------
    // SUCCESSFUL DEPOSIT
    // --------------------------------------------------

    private boolean createDeposit(
            String idempotencyKey,
            Long accountId,
            BigDecimal amount,
            String description) {

        if (transactionExists(idempotencyKey)) {
            return false;
        }

        insertTransaction(
                idempotencyKey,
                null,
                accountId,
                "DEPOSIT",
                amount,
                "SUCCESS",
                description
        );

        int updated = jdbcTemplate.update(
                "UPDATE account " +
                        "SET balance = balance + ? " +
                        "WHERE account_id = ? AND status = 'ACTIVE'",
                amount,
                accountId
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not update deposit account: " + accountId
            );
        }

        return true;
    }

    // --------------------------------------------------
    // SUCCESSFUL WITHDRAWAL
    // --------------------------------------------------

    private boolean createWithdrawal(
            String idempotencyKey,
            Long accountId,
            BigDecimal amount,
            String description) {

        if (transactionExists(idempotencyKey)) {
            return false;
        }

        int updated = jdbcTemplate.update(
                "UPDATE account " +
                        "SET balance = balance - ? " +
                        "WHERE account_id = ? " +
                        "AND status = 'ACTIVE' " +
                        "AND balance >= ?",
                amount,
                accountId,
                amount
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not update withdrawal account: " + accountId
            );
        }

        insertTransaction(
                idempotencyKey,
                accountId,
                null,
                "WITHDRAWAL",
                amount,
                "SUCCESS",
                description
        );

        return true;
    }

    // --------------------------------------------------
    // SUCCESSFUL TRANSFER
    // --------------------------------------------------

    private boolean createTransfer(
            String idempotencyKey,
            Long fromAccountId,
            Long toAccountId,
            BigDecimal amount) {

        if (transactionExists(idempotencyKey)) {
            return false;
        }

        int debited = jdbcTemplate.update(
                "UPDATE account " +
                        "SET balance = balance - ? " +
                        "WHERE account_id = ? " +
                        "AND status = 'ACTIVE' " +
                        "AND balance >= ?",
                amount,
                fromAccountId,
                amount
        );

        if (debited != 1) {
            throw new IllegalStateException(
                    "Could not debit transfer source account: "
                            + fromAccountId
            );
        }

        int credited = jdbcTemplate.update(
                "UPDATE account " +
                        "SET balance = balance + ? " +
                        "WHERE account_id = ? AND status = 'ACTIVE'",
                amount,
                toAccountId
        );

        if (credited != 1) {
            throw new IllegalStateException(
                    "Could not credit transfer destination account: "
                            + toAccountId
            );
        }

        insertTransaction(
                idempotencyKey,
                fromAccountId,
                toAccountId,
                "TRANSFER",
                amount,
                "SUCCESS",
                "Synthetic test account transfer"
        );

        return true;
    }

    // --------------------------------------------------
    // FAILED TRANSACTION
    // --------------------------------------------------

    private boolean createFailedTransaction(
            String idempotencyKey,
            Long fromAccountId,
            Long toAccountId,
            String transactionType,
            BigDecimal amount,
            String failureReason,
            String description) {

        if (transactionExists(idempotencyKey)) {
            return false;
        }

        Long transactionId = insertTransaction(
                idempotencyKey,
                fromAccountId,
                toAccountId,
                transactionType,
                amount,
                "FAILED",
                description
        );

        jdbcTemplate.update(
                "INSERT INTO failed_transaction " +
                        "(transaction_id, failure_reason) " +
                        "VALUES (?, ?)",
                transactionId,
                failureReason
        );

        return true;
    }

    // --------------------------------------------------
    // COMMON TRANSACTION INSERT
    // --------------------------------------------------

    private Long insertTransaction(
            String idempotencyKey,
            Long fromAccountId,
            Long toAccountId,
            String transactionType,
            BigDecimal amount,
            String status,
            String description) {

        return jdbcTemplate.queryForObject(
                "INSERT INTO bank_transaction (" +
                        "idempotency_key, from_account_id, to_account_id, " +
                        "transaction_type, amount, status, description, created_at" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                        "RETURNING transaction_id",

                Long.class,

                idempotencyKey,
                fromAccountId,
                toAccountId,
                transactionType,
                amount,
                status,
                description,
                LocalDateTime.now()
        );
    }

    // --------------------------------------------------
    // IDEMPOTENCY CHECK
    // --------------------------------------------------

    private boolean transactionExists(String idempotencyKey) {

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bank_transaction " +
                        "WHERE idempotency_key = ?",
                Integer.class,
                idempotencyKey
        );

        return count != null && count > 0;
    }

    // --------------------------------------------------
    // FIND DIFFERENT CUSTOMER ACCOUNT
    // --------------------------------------------------

    private Map<String, Object> findDifferentCustomerAccount(
            List<Map<String, Object>> accounts,
            int sourceIndex) {

        Long sourceCustomerId =
                ((Number) accounts.get(sourceIndex).get("customer_id"))
                        .longValue();

        for (int offset = 1; offset < accounts.size(); offset++) {

            int destinationIndex =
                    (sourceIndex + offset) % accounts.size();

            Map<String, Object> destination =
                    accounts.get(destinationIndex);

            Long destinationCustomerId =
                    ((Number) destination.get("customer_id"))
                            .longValue();

            if (!sourceCustomerId.equals(destinationCustomerId)) {
                return destination;
            }
        }

        return null;
    }

    // --------------------------------------------------
    // TEST USERS
    // --------------------------------------------------

    private List<TestUser> getTestUsers() {

        return Arrays.asList(
                new TestUser("Aarav Sharma", "aarav_sharma",
                        "Aarav@12345", "7000000001"),
                new TestUser("Ananya Verma", "ananya_verma",
                        "Ananya@12345", "7000000002"),
                new TestUser("Rohan Mehta", "rohan_mehta",
                        "Rohan@12345", "7000000003"),
                new TestUser("Priya Kapoor", "priya_kapoor",
                        "Priya@12345", "7000000004"),
                new TestUser("Arjun Malhotra", "arjun_malhotra",
                        "Arjun@12345", "7000000005"),
                new TestUser("Sneha Patel", "sneha_patel",
                        "Sneha@12345", "7000000006"),
                new TestUser("Aditya Singh", "aditya_singh",
                        "Aditya@12345", "7000000007"),
                new TestUser("Ishita Gupta", "ishita_gupta",
                        "Ishita@12345", "7000000008"),
                new TestUser("Kabir Khanna", "kabir_khanna",
                        "Kabir@12345", "7000000009"),
                new TestUser("Meera Nair", "meera_nair",
                        "Meera@12345", "7000000010"),
                new TestUser("Vivaan Joshi", "vivaan_joshi",
                        "Vivaan@12345", "7000000011"),
                new TestUser("Aditi Rao", "aditi_rao",
                        "Aditi@12345", "7000000012"),
                new TestUser("Rahul Bansal", "rahul_bansal",
                        "Rahul@12345", "7000000013"),
                new TestUser("Pooja Iyer", "pooja_iyer",
                        "Pooja@12345", "7000000014"),
                new TestUser("Karan Malhotra", "karan_malhotra",
                        "Karan@12345", "7000000015"),
                new TestUser("Nisha Agarwal", "nisha_agarwal",
                        "Nisha@12345", "7000000016"),
                new TestUser("Siddharth Das", "siddharth_das",
                        "Siddharth@12345", "7000000017"),
                new TestUser("Kavya Reddy", "kavya_reddy",
                        "Kavya@12345", "7000000018"),
                new TestUser("Devansh Mishra", "devansh_mishra",
                        "Devansh@12345", "7000000019"),
                new TestUser("Simran Kaur", "simran_kaur",
                        "Simran@12345", "7000000020")
        );
    }

    // --------------------------------------------------
    // ADMIN ID
    // --------------------------------------------------

    private Long getTestAdminId() {

        List<Long> adminIds = jdbcTemplate.queryForList(
                "SELECT user_id FROM app_user " +
                        "WHERE role = 'ADMIN' " +
                        "ORDER BY user_id LIMIT 1",
                Long.class
        );

        if (adminIds.isEmpty()) {
            throw new IllegalStateException(
                    "An existing ADMIN user is required to seed reviewed records."
            );
        }

        return adminIds.get(0);
    }

    // --------------------------------------------------
    // TEST USER MODEL
    // --------------------------------------------------

    private static class TestUser {

        private final String fullName;
        private final String username;
        private final String password;
        private final String phone;

        private TestUser(
                String fullName,
                String username,
                String password,
                String phone) {

            this.fullName = fullName;
            this.username = username;
            this.password = password;
            this.phone = phone;
        }

        private String email() {
            return username + "@example.test";
        }

        private String address() {
            return "Test Address " + phone.substring(7)
                    + ", Rajpura, Punjab, India";
        }
    }
}
