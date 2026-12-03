
package com.banking.service;

import com.banking.dto.request.AccountApplicationRequest;
import com.banking.dto.response.AdminApplicationResponse;
import com.banking.model.Account;
import com.banking.model.AccountApplication;
import com.banking.model.AppUser;
import com.banking.model.Customer;
import com.banking.repository.AccountApplicationRepository;
import com.banking.repository.AppUserRepository;
import com.banking.repository.CustomerRepository;
import com.banking.repository.CustomerKycRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AccountApplicationService {

    private final AccountApplicationRepository applicationRepository;
    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final AppUserRepository appUserRepository;
    private final EmailService emailService;
    private final CustomerKycRepository customerKycRepository;
    private final TransactionPinService transactionPinService;

    public AccountApplicationService(
            AccountApplicationRepository applicationRepository,
            CustomerRepository customerRepository,
            AccountService accountService,
            AppUserRepository appUserRepository,
            EmailService emailService,
            CustomerKycRepository customerKycRepository,
            TransactionPinService transactionPinService) {

        this.applicationRepository = applicationRepository;
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.appUserRepository = appUserRepository;
        this.emailService = emailService;
        this.customerKycRepository = customerKycRepository;
        this.transactionPinService = transactionPinService;
    }

    // Submit an application only after PIN and customer-detail verification.
    @Transactional
    public Long submitApplication(
            Long userId,
            AccountApplicationRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Application details are required.");
        }

        String accountType = request.getAccountType();

        if (accountType == null ||
                (!accountType.equalsIgnoreCase("SAVINGS")
                        && !accountType.equalsIgnoreCase("CURRENT"))) {

            throw new IllegalArgumentException(
                    "Account type must be SAVINGS or CURRENT.");
        }

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found."));

        // Verify the existing transaction PIN.
        transactionPinService.verifyTransactionPin(
                userId,
                request.getPin()
        );

        // Verify submitted details against the saved customer profile.
        verifyCustomerDetails(customer, request);

        String normalizedAccountType =
                accountType.trim().toUpperCase(Locale.ROOT);

        if (applicationRepository.existsPendingApplication(
                customer.getCustomerId(),
                normalizedAccountType)) {

            throw new IllegalStateException(
                    "You already have a pending "
                            + normalizedAccountType
                            + " account application."
            );
        }

        // Create the application only after all validations pass.
        AccountApplication application = new AccountApplication();

        application.setCustomerId(customer.getCustomerId());
        application.setAccountType(normalizedAccountType);

        Long applicationId = applicationRepository.save(application);

        // Send confirmation after successful application submission.
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Applicant user not found."
                ));

        emailService.sendApplicationSubmittedEmail(
                user.getEmail(),
                user.getUsername()
        );

        return applicationId;
    }

    private void verifyCustomerDetails(
            Customer customer,
            AccountApplicationRequest request) {

        if (isBlank(request.getFullName())
                || isBlank(request.getPhone())
                || isBlank(request.getAddress())) {

            throw new IllegalArgumentException(
                    "Full name, phone number and address are required.");
        }

        boolean nameMatches = normalizeText(customer.getFullName())
                .equals(normalizeText(request.getFullName()));

        boolean phoneMatches = normalizePhone(customer.getPhone())
                .equals(normalizePhone(request.getPhone()));

        boolean addressMatches = normalizeText(customer.getAddress())
                .equals(normalizeText(request.getAddress()));

        if (!nameMatches || !phoneMatches || !addressMatches) {
            throw new IllegalArgumentException(
                    "Customer details do not match our records. "
                            + "Please check your registered details."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String normalizeText(String value) {
        if (value == null) {
            return "";
        }

        return value.trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        if (phone == null) {
            return "";
        }

        return phone.trim().replaceAll("[\\s()-]", "");
    }

    // Retrieve applications belonging to the logged-in customer.
    public List<AccountApplication> getMyApplications(Long userId) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found"));

        return applicationRepository.findByCustomerId(
                customer.getCustomerId());
    }

    // Retrieve all applications with customer details for the admin portal.
    public List<AdminApplicationResponse> getAllApplicationsForAdmin() {
        return applicationRepository.findAllApplicationsForAdmin();
    }

    @Transactional
    public Account approveApplication(
            Long applicationId,
            Long adminUserId) {

        AccountApplication application =
                applicationRepository.findByIdForUpdate(applicationId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Application not found"));

        if (!"PENDING".equals(application.getStatus()) &&
                !"UNDER_REVIEW".equals(application.getStatus())) {

            throw new IllegalStateException(
                    "Application has already been reviewed");
        }

        Customer customer = customerRepository.findById(
                application.getCustomerId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Customer profile not found"));

        AppUser user = appUserRepository.findById(customer.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Applicant user not found"));

        // KYC must be verified before account approval.
        com.banking.model.CustomerKyc kyc =
                customerKycRepository.findByCustomerId(
                        customer.getCustomerId()
                ).orElseThrow(() -> new IllegalStateException(
                        "Applicant has not submitted KYC documents."
                ));

        if (!"VERIFIED".equals(kyc.getKycStatus())) {
            throw new IllegalStateException(
                    "KYC must be verified before approving the application.");
        }

        // Check whether this customer already has any bank account.
        boolean isFirstAccount = accountService
                .getAccountsByUserId(customer.getUserId())
                .isEmpty();

        // Create the newly approved bank account.
        Account account = accountService.createAccountForUser(
                customer.getUserId(),
                application.getAccountType()
        );

        int updated = applicationRepository.approve(
                applicationId,
                adminUserId
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not approve account application");
        }

        // Notify the customer without changing their existing login password.
        if (isFirstAccount) {

            emailService.sendFirstAccountApprovedEmail(
                    user.getEmail(),
                    user.getUsername(),
                    account.getAccountType(),
                    account.getAccountNumber()
            );

        } else {

            emailService.sendAdditionalAccountApprovedEmail(
                    user.getEmail(),
                    user.getUsername(),
                    account.getAccountType(),
                    account.getAccountNumber()
            );
        }

        return account;
    }

    @Transactional
    public void rejectApplication(
            Long applicationId,
            Long adminUserId,
            String rejectionReason) {

        if (rejectionReason == null ||
                rejectionReason.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Rejection reason is required");
        }

        AccountApplication application =
                applicationRepository.findByIdForUpdate(applicationId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Application not found"));

        if (!"PENDING".equals(application.getStatus()) &&
                !"UNDER_REVIEW".equals(application.getStatus())) {

            throw new IllegalStateException(
                    "Application has already been reviewed");
        }

        int updated = applicationRepository.reject(
                applicationId,
                adminUserId,
                rejectionReason.trim()
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not reject account application");
        }

        Customer customer = customerRepository.findById(
                application.getCustomerId()
        ).orElseThrow(() -> new IllegalArgumentException(
                "Customer profile not found"));

        AppUser user = appUserRepository.findById(customer.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Applicant user not found"));

        emailService.sendApplicationRejectedEmail(
                user.getEmail(),
                user.getUsername(),
                rejectionReason.trim()
        );
    }
    @Transactional
    public Long submitApplicationAfterPinSetup(Long userId, String pin) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found."
                ));

        boolean kycVerified = customerKycRepository
                .findByCustomerId(customer.getCustomerId())
                .map(kyc -> "VERIFIED".equalsIgnoreCase(kyc.getKycStatus()))
                .orElse(false);

        if (!kycVerified) {
            throw new IllegalStateException(
                    "Your KYC must be approved before applying for an account."
            );
        }

        String accountType = customer.getAccountType();

        if (accountType == null || accountType.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Your selected account type could not be found."
            );
        }

        transactionPinService.verifyTransactionPin(userId, pin);

        Long existingApplicationId =
                applicationRepository.findExistingOnboardingApplication(
                        customer.getCustomerId(),
                        accountType.trim().toUpperCase(Locale.ROOT)
                ).orElse(null);

        if (existingApplicationId != null) {
            return existingApplicationId;
        }

        AccountApplicationRequest request = new AccountApplicationRequest();

        request.setAccountType(accountType);
        request.setPin(pin);
        request.setFullName(customer.getFullName());
        request.setPhone(customer.getPhone());
        request.setAddress(customer.getAddress());

        return submitApplication(userId, request);
    }
}
