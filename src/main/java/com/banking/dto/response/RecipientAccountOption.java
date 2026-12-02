
package com.banking.dto.response;

public class RecipientAccountOption {

    private Long accountId;
    private String accountType;
    private String maskedAccountNumber;

    public RecipientAccountOption() {
    }

    public RecipientAccountOption(
            Long accountId,
            String accountType,
            String maskedAccountNumber) {
        this.accountId = accountId;
        this.accountType = accountType;
        this.maskedAccountNumber = maskedAccountNumber;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getAccountType() {
        return accountType;
    }

    public String getMaskedAccountNumber() {
        return maskedAccountNumber;
    }
}
