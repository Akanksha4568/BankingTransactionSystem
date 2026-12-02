package com.banking.model;

public class KycSubmissionAccessDetails {

    private Long customerId;
    private String accountType;

    public KycSubmissionAccessDetails(
            Long customerId,
            String accountType) {
        this.customerId = customerId;
        this.accountType = accountType;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getAccountType() {
        return accountType;
    }
}