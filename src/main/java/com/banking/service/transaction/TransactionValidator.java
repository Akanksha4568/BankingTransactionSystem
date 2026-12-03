
package com.banking.service.transaction;

import com.banking.exception.AccountNotFoundException;
import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidTransactionException;
import com.banking.model.Account;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Centralizes business validation rules for banking transactions.
 *
 * <p>Validates transaction amounts, account status, available balance,
 * and transfer account combinations before transaction processing.</p>
 */
@Component
public class TransactionValidator {

    /**
     * Ensures that a transaction amount is not null, zero, or negative.
     *
     * @param amount amount requested for the transaction
     * @throws InvalidTransactionException if the amount is invalid
     */
    public void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException(
                    "Transaction amount must be greater than zero."
            );
        }
    }

    /**
     * Checks that an account exists and is currently active.
     *
     * @param account account to validate
     * @throws AccountNotFoundException if the account does not exist
     * @throws InvalidTransactionException if the account is not active
     */
    public void validateAccount(Account account) {
        if (account == null) {
            throw new AccountNotFoundException("Account does not exist.");
        }

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new InvalidTransactionException("Account is not active.");
        }
    }

    /**
     * Verifies that an account has sufficient funds for a transaction.
     *
     * @param account account from which money will be deducted
     * @param amount amount to be deducted
     * @throws AccountNotFoundException if the account does not exist
     * @throws InvalidTransactionException if the account or amount is invalid
     * @throws InsufficientBalanceException if the available balance is too low
     */
    public void validateSufficientBalance(Account account, BigDecimal amount) {
        validateAccount(account);
        validateAmount(amount);

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    "Insufficient account balance."
            );
        }
    }

    /**
     * Validates both accounts involved in a transfer and prevents
     * transfers where the sender and receiver are the same account.
     *
     * @param fromAccount account sending the money
     * @param toAccount account receiving the money
     * @throws AccountNotFoundException if either account does not exist
     * @throws InvalidTransactionException if either account is inactive
     *                                     or both accounts are identical
     */
    public void validateTransferAccounts(Account fromAccount, Account toAccount) {
        validateAccount(fromAccount);
        validateAccount(toAccount);

        if (Objects.equals(fromAccount.getAccountId(), toAccount.getAccountId())) {
            throw new InvalidTransactionException(
                    "Cannot transfer money to the same account."
            );
        }
    }
}
