
package com.banking.service;

import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.dto.response.RecipientAccountOption;
import com.banking.dto.response.RecipientDetailsResponse;
import com.banking.repository.AccountRepository;
import com.banking.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;

    public AccountService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
    }

    public Optional<Account> getAccountById(Long accountId) {
        return accountRepository.findById(accountId);
    }

    public Optional<Account> getAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber);
    }

    // Get all accounts belonging to a user
    public List<Account> getAccountsByUserId(Long userId) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer profile not found."));

        return accountRepository.findAllByCustomerId(
                customer.getCustomerId()
        );
    }


    @Transactional
    public Account createAccountForUser(Long userId, String accountType) {

        // Validate account type
        if (accountType == null ||
                (!accountType.equalsIgnoreCase("SAVINGS")
                        && !accountType.equalsIgnoreCase("CURRENT"))) {

            throw new IllegalArgumentException(
                    "Account type must be SAVINGS or CURRENT."
            );
        }

        // Find customer associated with logged-in user
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer profile not found.")
                );

        // Create new account
        Account account = new Account();

        account.setCustomerId(customer.getCustomerId());
        account.setAccountNumber("BANK" + System.currentTimeMillis());
        account.setAccountType(accountType.toUpperCase());
        account.setBalance(BigDecimal.ZERO);
        account.setCurrency("INR");
        account.setStatus("ACTIVE");

        // Save account in database
        return accountRepository.save(account);
    }

    public RecipientDetailsResponse findRecipientByPhone(
            String phone,
            Long senderUserId) {

        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Recipient phone number is required."
            );
        }

        Customer recipient = customerRepository.findByPhone(phone.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No customer found with this phone number."
                        )
                );

        if (recipient.getUserId().equals(senderUserId)) {
            throw new IllegalArgumentException(
                    "You cannot transfer money to your own account."
            );
        }

        List<Account> recipientAccounts =
                accountRepository.findActiveAccountsByCustomerId(
                        recipient.getCustomerId()
                );

        if (recipientAccounts.isEmpty()) {
            throw new IllegalArgumentException(
                    "Recipient does not have any active bank accounts."
            );
        }

        List<RecipientAccountOption> accountOptions =
                recipientAccounts.stream()
                        .map(account -> {
                            String accountNumber = account.getAccountNumber();

                            String maskedNumber = "****" +
                                    accountNumber.substring(
                                            Math.max(0, accountNumber.length() - 4)
                                    );

                            return new RecipientAccountOption(
                                    account.getAccountId(),
                                    account.getAccountType(),
                                    maskedNumber
                            );
                        })
                        .collect(Collectors.toList());

        return new RecipientDetailsResponse(
                recipient.getFullName(),
                accountOptions
        );
    }



    public List<Account> getAllAccounts() {
        return accountRepository.findAllAccounts();
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAllCustomers();
    }


}
