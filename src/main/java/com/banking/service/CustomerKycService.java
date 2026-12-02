
package com.banking.service;

import com.banking.model.AppUser;
import com.banking.model.Customer;
import com.banking.model.CustomerKyc;
import com.banking.model.KycSubmissionAccessDetails;
import com.banking.dto.request.KycSubmissionRequest;
import com.banking.repository.AppUserRepository;
import com.banking.repository.CustomerKycRepository;
import com.banking.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
public class CustomerKycService {

    private static final List<String> ALLOWED_DOCUMENT_TYPES =
            Arrays.asList(
                    "PAN_CARD",
                    "PASSPORT",
                    "VOTER_ID",
                    "DRIVING_LICENSE"
            );

    private final CustomerKycRepository kycRepository;
    private final KycDocumentStorageService documentStorageService;
    private final KycSubmissionAccessService kycAccessService;
    private final CustomerRepository customerRepository;
    private final AppUserRepository appUserRepository;
    private final EmailService emailService;

    public CustomerKycService(
            CustomerKycRepository kycRepository,
            KycDocumentStorageService documentStorageService,
            KycSubmissionAccessService kycAccessService,
            CustomerRepository customerRepository,
            AppUserRepository appUserRepository,
            EmailService emailService) {

        this.kycRepository = kycRepository;
        this.documentStorageService = documentStorageService;
        this.kycAccessService = kycAccessService;
        this.customerRepository = customerRepository;
        this.appUserRepository = appUserRepository;
        this.emailService = emailService;
    }

    @Transactional
    public CustomerKyc submitKyc(
            String token,
            KycSubmissionRequest request,
            MultipartFile identityDocument,
            MultipartFile addressDocument) {

        // Consume the token and retrieve customer ID and account type.
        KycSubmissionAccessDetails accessDetails =
                kycAccessService.consumeAccessToken(token);

        Long customerId = accessDetails.getCustomerId();
        String accountType = accessDetails.getAccountType();

        if (accountType == null || accountType.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Account type information is missing."
            );
        }

        if (kycRepository.findByCustomerId(customerId).isPresent()) {
            throw new IllegalStateException(
                    "KYC has already been submitted."
            );
        }

        String documentType = request.getDocumentType()
                .trim()
                .toUpperCase();

        if (!ALLOWED_DOCUMENT_TYPES.contains(documentType)) {
            throw new IllegalArgumentException(
                    "Invalid identity document type."
            );
        }

        if (request.getDateOfBirth() == null ||
                !request.getDateOfBirth().isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Please provide a valid date of birth."
            );
        }

        String identityPath =
                documentStorageService.storeDocument(identityDocument);

        String addressPath =
                documentStorageService.storeDocument(addressDocument);

        CustomerKyc kyc = new CustomerKyc();

        kyc.setCustomerId(customerId);
        kyc.setDateOfBirth(request.getDateOfBirth());
        kyc.setOccupation(request.getOccupation().trim());
        kyc.setCity(request.getCity().trim());
        kyc.setState(request.getState().trim());
        kyc.setPinCode(request.getPinCode().trim());
        kyc.setDocumentType(documentType);
        kyc.setDocumentNumber(request.getDocumentNumber().trim());
        kyc.setIdentityDocumentPath(identityPath);
        kyc.setAddressDocumentPath(addressPath);

        CustomerKyc savedKyc = kycRepository.save(kyc);

        // Find the customer and corresponding user.
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer profile not found."
                ));

        AppUser user = appUserRepository.findById(customer.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Applicant user not found."
                ));

        // Send confirmation only after application submission.
        emailService.sendApplicationSubmittedEmail(
                user.getEmail(),
                user.getUsername()
        );

        return savedKyc;
    }
}
