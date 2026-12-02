
package com.banking.service;

import com.banking.model.CustomerKyc;
import com.banking.dto.request.KycSubmissionRequest;
import com.banking.repository.CustomerKycRepository;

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

    public CustomerKycService(
            CustomerKycRepository kycRepository,
            KycDocumentStorageService documentStorageService,
            KycSubmissionAccessService kycAccessService) {

        this.kycRepository = kycRepository;
        this.documentStorageService = documentStorageService;
        this.kycAccessService = kycAccessService;
    }

    @Transactional
    public CustomerKyc submitKyc(
            String token,
            KycSubmissionRequest request,
            MultipartFile identityDocument,
            MultipartFile addressDocument) {

        // Validate and consume the temporary KYC access token.
        Long customerId = kycAccessService.consumeAccessToken(token);

        if (kycRepository.findByCustomerId(customerId).isPresent()) {
            throw new IllegalStateException(
                    "KYC has already been submitted.");
        }

        String documentType = request.getDocumentType()
                .trim()
                .toUpperCase();

        if (!ALLOWED_DOCUMENT_TYPES.contains(documentType)) {
            throw new IllegalArgumentException(
                    "Invalid identity document type.");
        }

        if (request.getDateOfBirth() == null ||
                !request.getDateOfBirth().isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Please provide a valid date of birth.");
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

        return kycRepository.save(kyc);
    }
}
