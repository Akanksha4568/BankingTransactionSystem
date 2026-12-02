
package com.banking.controller;

import com.banking.model.CustomerKyc;
import com.banking.dto.request.KycSubmissionRequest;
import com.banking.service.CustomerKycService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/kyc")
public class CustomerKycController {

    private final CustomerKycService kycService;

    public CustomerKycController(CustomerKycService kycService) {
        this.kycService = kycService;
    }

    @PostMapping(
            value = "/submit",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<Map<String, Object>> submitKyc(

            @RequestHeader("X-KYC-Token") String token,

            @Valid
            @RequestPart("kycDetails")
            KycSubmissionRequest request,

            @RequestPart("identityDocument")
            MultipartFile identityDocument,

            @RequestPart("addressDocument")
            MultipartFile addressDocument) {

        CustomerKyc kyc = kycService.submitKyc(
                token,
                request,
                identityDocument,
                addressDocument
        );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "KYC submitted successfully.");
        response.put("kycId", kyc.getKycId());
        response.put("kycStatus", kyc.getKycStatus());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
