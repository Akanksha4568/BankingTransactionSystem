
package com.banking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class TransactionPinRequest {

    @NotBlank(message = "Transaction PIN is required.")
    @Pattern(
            regexp = "^\\d{4}$",
            message = "Transaction PIN must contain exactly 4 digits."
    )
    private String pin;

    @NotBlank(message = "PIN confirmation is required.")
    @Pattern(
            regexp = "^\\d{4}$",
            message = "Confirmation PIN must contain exactly 4 digits."
    )
    private String confirmPin;

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    public String getConfirmPin() {
        return confirmPin;
    }

    public void setConfirmPin(String confirmPin) {
        this.confirmPin = confirmPin;
    }
}
