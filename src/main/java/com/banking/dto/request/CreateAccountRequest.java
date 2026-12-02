
package com.banking.dto.request;

public class CreateAccountRequest {

    private String accountType;

    public CreateAccountRequest() {
    }

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }
}
