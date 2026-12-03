
package com.banking.testdata;

import com.banking.model.AppUser;
import com.banking.model.Customer;
import com.banking.model.Account;

import com.banking.repository.AppUserRepository;
import com.banking.repository.CustomerRepository;
import com.banking.repository.AccountRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Component
@Profile("testdata")
@ConditionalOnProperty(
        name = "banking.testdata.enabled",
        havingValue = "true"
)
public class TestDataGenerator implements CommandLineRunner {

    private final PasswordEncoder passwordEncoder;
    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;

    public TestDataGenerator(
            PasswordEncoder passwordEncoder,
            AppUserRepository appUserRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository) {

        this.passwordEncoder = passwordEncoder;
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {

        System.out.println("--------------------------------------");
        System.out.println("NORTHSTAR BANK TEST DATA GENERATOR");
        System.out.println("--------------------------------------");

        int createdUsers = 0;
        int createdCustomers = 0;

        for (TestUser testUser : getTestUsers()) {

            Optional<AppUser> usernameMatch =
                    appUserRepository.findByUsername(testUser.username);

            Optional<AppUser> emailMatch =
                    appUserRepository.findByEmail(testUser.email());

            Long userId;

            if (usernameMatch.isPresent() || emailMatch.isPresent()) {

                if (!usernameMatch.isPresent()
                        || !emailMatch.isPresent()
                        || !usernameMatch.get().getUserId()
                        .equals(emailMatch.get().getUserId())) {

                    System.out.println(
                            "Skipping conflicting test user: "
                                    + testUser.username
                    );

                    continue;
                }

                userId = usernameMatch.get().getUserId();

            } else {

                AppUser user = new AppUser();

                user.setUsername(testUser.username);
                user.setEmail(testUser.email());

                user.setPasswordHash(
                        passwordEncoder.encode(testUser.password)
                );

                user.setRole("USER");
                user.setActive(true);

                userId = appUserRepository.save(user);

                createdUsers++;
            }

            appUserRepository.setTransactionPinIfAbsent(
                    userId,
                    passwordEncoder.encode("1234")
            );

            Optional<Customer> existingCustomer =
                    customerRepository.findByUserId(userId);

            if (!existingCustomer.isPresent()) {

                Customer customer = new Customer();

                customer.setUserId(userId);
                customer.setFullName(testUser.fullName);
                customer.setPhone(testUser.phone);
                customer.setAddress(testUser.address());

                customerRepository.save(customer);

                createdCustomers++;
            }
        }

        int createdAccounts = seedAccounts();

        System.out.println("--------------------------------------");
        System.out.println("TEST DATA GENERATION SUMMARY");
        System.out.println("--------------------------------------");
        System.out.println("New test users: " + createdUsers);
        System.out.println("New customer profiles: " + createdCustomers);
        System.out.println("New test accounts: " + createdAccounts);
        System.out.println("Existing matching records were reused.");
        System.out.println("--------------------------------------");
    }

    private int seedAccounts() {

        int createdAccounts = 0;

        List<TestUser> users = getTestUsers();

        for (int i = 0; i < users.size(); i++) {

            TestUser testUser = users.get(i);

            Optional<AppUser> appUser =
                    appUserRepository.findByUsername(testUser.username);

            if (!appUser.isPresent()) {
                continue;
            }

            Optional<Customer> customer =
                    customerRepository.findByUserId(
                            appUser.get().getUserId()
                    );

            if (!customer.isPresent()) {
                continue;
            }

            Long customerId = customer.get().getCustomerId();

            int accountsForCustomer = i < 10 ? 2 : 1;

            for (int j = 1; j <= accountsForCustomer; j++) {

                int accountNumberIndex = (i * 2) + j;

                String accountNumber = String.format(
                        "NSBTEST%010d",
                        accountNumberIndex
                );

                Optional<Account> existingAccount =
                        accountRepository.findByAccountNumber(accountNumber);

                if (existingAccount.isPresent()) {
                    continue;
                }

                Account account = new Account();

                account.setCustomerId(customerId);
                account.setAccountNumber(accountNumber);

                if (j == 1) {
                    account.setAccountType("SAVINGS");
                } else {
                    account.setAccountType("CURRENT");
                }

                BigDecimal balance = new BigDecimal(
                        5000 + (i * 2500) + (j * 1000)
                );

                account.setBalance(balance);
                account.setCurrency("INR");

                if (i % 10 == 8) {
                    account.setStatus("FROZEN");
                } else if (i % 10 == 9) {
                    account.setStatus("CLOSED");
                } else {
                    account.setStatus("ACTIVE");
                }

                accountRepository.save(account);

                createdAccounts++;
            }
        }

        return createdAccounts;
    }

    private List<TestUser> getTestUsers() {

        return Arrays.asList(
                new TestUser("Aarav Sharma", "aarav_sharma",
                        "Aarav@12345", "7000000001"),
                new TestUser("Ananya Verma", "ananya_verma",
                        "Ananya@12345", "7000000002"),
                new TestUser("Rohan Mehta", "rohan_mehta",
                        "Rohan@12345", "7000000003"),
                new TestUser("Priya Kapoor", "priya_kapoor",
                        "Priya@12345", "7000000004"),
                new TestUser("Arjun Malhotra", "arjun_malhotra",
                        "Arjun@12345", "7000000005"),
                new TestUser("Sneha Patel", "sneha_patel",
                        "Sneha@12345", "7000000006"),
                new TestUser("Aditya Singh", "aditya_singh",
                        "Aditya@12345", "7000000007"),
                new TestUser("Ishita Gupta", "ishita_gupta",
                        "Ishita@12345", "7000000008"),
                new TestUser("Kabir Khanna", "kabir_khanna",
                        "Kabir@12345", "7000000009"),
                new TestUser("Meera Nair", "meera_nair",
                        "Meera@12345", "7000000010"),
                new TestUser("Vivaan Joshi", "vivaan_joshi",
                        "Vivaan@12345", "7000000011"),
                new TestUser("Aditi Rao", "aditi_rao",
                        "Aditi@12345", "7000000012"),
                new TestUser("Rahul Bansal", "rahul_bansal",
                        "Rahul@12345", "7000000013"),
                new TestUser("Pooja Iyer", "pooja_iyer",
                        "Pooja@12345", "7000000014"),
                new TestUser("Karan Malhotra", "karan_malhotra",
                        "Karan@12345", "7000000015"),
                new TestUser("Nisha Agarwal", "nisha_agarwal",
                        "Nisha@12345", "7000000016"),
                new TestUser("Siddharth Das", "siddharth_das",
                        "Siddharth@12345", "7000000017"),
                new TestUser("Kavya Reddy", "kavya_reddy",
                        "Kavya@12345", "7000000018"),
                new TestUser("Devansh Mishra", "devansh_mishra",
                        "Devansh@12345", "7000000019"),
                new TestUser("Simran Kaur", "simran_kaur",
                        "Simran@12345", "7000000020")
        );
    }

    private static class TestUser {

        private final String fullName;
        private final String username;
        private final String password;
        private final String phone;

        private TestUser(
                String fullName,
                String username,
                String password,
                String phone) {

            this.fullName = fullName;
            this.username = username;
            this.password = password;
            this.phone = phone;
        }

        private String email() {
            return username + "@example.test";
        }

        private String address() {
            return "Test Address " + phone.substring(7)
                    + ", Rajpura, Punjab, India";
        }
    }
}
