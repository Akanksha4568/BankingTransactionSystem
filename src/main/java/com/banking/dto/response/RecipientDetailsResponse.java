
package com.banking.dto.response;

import java.util.List;

public class RecipientDetailsResponse {

    private String fullName;
    private List<RecipientAccountOption> accounts;

    public RecipientDetailsResponse() {
    }

    public RecipientDetailsResponse(
            String fullName,
            List<RecipientAccountOption> accounts) {
        this.fullName = fullName;
        this.accounts = accounts;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public List<RecipientAccountOption> getAccounts() {
        return accounts;
    }

    public void setAccounts(List<RecipientAccountOption> accounts) {
        this.accounts = accounts;
    }
}
