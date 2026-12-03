
package com.banking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AccountApplicationRequest {

    @NotBlank(message = "Account type is required.")
    @Pattern(
            regexp = "(?i)^(SAVINGS|CURRENT)$",
            message = "Account type must be SAVINGS or CURRENT."
    )
    private String accountType;

    @NotBlank(message = "Transaction PIN is required.")
    @Pattern(
            regexp = "^\\d{4}$",
            message = "Transaction PIN must contain exactly 4 digits."
    )
    private String pin;

    @NotBlank(message = "Full name is required.")
    @Size(max = 100, message = "Full name cannot exceed 100 characters.")
    private String fullName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(
            regexp = "^\\+?[0-9]{7,15}$",
            message = "Enter a valid phone number."
    )
    private String phone;

    @NotBlank(message = "Address is required.")
    private String address;

    public String getAccountType() {
        return accountType;
    }

    public void setAccountType(String accountType) {
        this.accountType = accountType;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
