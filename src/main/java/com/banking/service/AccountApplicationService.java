
package com.banking.service;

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

@Service
public class AccountApplicationService {

    private final AccountApplicationRepository applicationRepository;
    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final AppUserRepository appUserRepository;
    private final PasswordSetupService passwordSetupService;
    private final EmailService emailService;
    private final CustomerKycRepository customerKycRepository;

    public AccountApplicationService(
            AccountApplicationRepository applicationRepository,
            CustomerRepository customerRepository,
            AccountService accountService,
            AppUserRepository appUserRepository,
            PasswordSetupService passwordSetupService,
            EmailService emailService,
            CustomerKycRepository customerKycRepository) {

        this.applicationRepository = applicationRepository;
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.appUserRepository = appUserRepository;
        this.passwordSetupService = passwordSetupService;
        this.emailService = emailService;
        this.customerKycRepository = customerKycRepository;
    }

    @Transactional
    public Long submitApplication(Long userId, String accountType) {

        if (accountType == null ||
                (!accountType.equalsIgnoreCase("SAVINGS")
                        && !accountType.equalsIgnoreCase("CURRENT"))) {

            throw new IllegalArgumentException(
                    "Account type must be SAVINGS or CURRENT");
        }

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found"));

        AccountApplication application = new AccountApplication();

        application.setCustomerId(customer.getCustomerId());
        application.setAccountType(accountType.toUpperCase());

        return applicationRepository.save(application);
    }

    public List<AccountApplication> getMyApplications(Long userId) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found"));

        return applicationRepository.findByCustomerId(
                customer.getCustomerId());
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
                    "KYC must be verified before approving the application."
            );
        }

        // Create the actual bank account only after approval.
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

        // Generate and email the password setup OTP.
        passwordSetupService.generatePasswordSetupOtp(
                user.getUserId(),
                user.getEmail()
        );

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
                rejectionReason.trim()
        );
    }
}
