
package com.banking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private static final Logger logger =
            LoggerFactory.getLogger(EmailService.class);

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendEmail(String recipient, String subject, String body) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("NorthStar <" + senderEmail + ">");
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);

        mailSender.send(message);
    }

    public void sendRegistrationOtp(
            String recipient, String username, String otp) {

        String subject = "Northstar Bank - Email Verification";

        String body = "Hello " + username + ",\n\n"
                + "Thank you for registering with Northstar Bank.\n\n"
                + "Your email verification OTP is: " + otp + "\n\n"
                + "This OTP is valid for 5 minutes.\n"
                + "Do not share this code with anyone.\n\n"
                + "After email verification, your account application "
                + "will be submitted for admin review.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }

    public void sendPasswordSetupOtp(
            String recipient, String username, String otp) {

        String subject = "Northstar Bank - Set Your Account Password";

        String body = "Hello " + username + ",\n\n"
                + "Your email has been verified successfully.\n\n"
                + "To activate your Northstar Bank login, set your password "
                + "using the following OTP:\n\n"
                + "OTP: " + otp + "\n\n"
                + "This OTP is valid for 10 minutes.\n"
                + "Do not share this code with anyone.\n\n"
                + "You can complete your KYC and apply for a bank account "
                + "after setting your password.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }

    public void sendTemporaryPasswordEmail(
            String recipient,
            String username,
            String temporaryPassword) {

        String subject = "Northstar Bank - Your Account Has Been Approved";

        String body = "Hello " + username + ",\n\n"
                + "Congratulations! Your bank account application "
                + "has been approved.\n\n"
                + "Your temporary login credentials are:\n\n"
                + "Username: " + username + "\n"
                + "Temporary Password: " + temporaryPassword + "\n\n"
                + "This password is valid for 24 hours and can only be used once.\n\n"
                + "Please log in using these credentials. You will be required "
                + "to create a new permanent password before accessing "
                + "your banking services.\n\n"
                + "Do not share these credentials with anyone.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }

    public void sendAdditionalAccountApprovedEmail(
            String recipient,
            String username,
            String accountType,
            String accountNumber) {

        String subject = "Northstar Bank - Additional Account Approved";

        String body = "Hello " + username + ",\n\n"
                + "Congratulations! Your additional bank account application "
                + "has been approved.\n\n"
                + "Your new account details are:\n\n"
                + "Account Type: " + accountType + "\n"
                + "Account Number: " + accountNumber + "\n\n"
                + "You can log in using your existing Northstar Bank credentials "
                + "to access this account.\n\n"
                + "No new login password is required.\n\n"
                + "Thank you for choosing Northstar Bank.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }

    public void sendApplicationSubmittedEmail(
            String recipient, String username) {

        String subject = "Northstar Bank - Application Received";

        String body = "Hello " + username + ",\n\n"
                + "Your bank account application has been successfully submitted.\n\n"
                + "Our admin team will review your application.\n"
                + "You will receive another email once a decision has been made.\n\n"
                + "Thank you for choosing Northstar Bank.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        try {
            sendEmail(recipient, subject, body);
        } catch (MailException exception) {
            logger.error(
                    "Application confirmation email could not be sent to {}",
                    recipient,
                    exception
            );
        }
    }

    public void sendApplicationRejectedEmail(
            String recipient,
            String username,
            String rejectionReason) {

        String subject = "Northstar Bank - Application Update";

        String body = "Hello " + username + ",\n\n"
                + "We regret to inform you that your bank account "
                + "application has been rejected.\n\n"
                + "Reason for rejection: " + rejectionReason + "\n\n"
                + "If you have questions, please contact our support team.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }
    public void sendFirstAccountApprovedEmail(
            String recipient,
            String username,
            String accountType,
            String accountNumber) {

        String subject = "Northstar Bank - Your First Account Is Approved";

        String body = "Hello " + username + ",\n\n"
                + "Congratulations! Your first bank account application "
                + "has been approved.\n\n"
                + "Your account details are:\n\n"
                + "Account Type: " + accountType + "\n"
                + "Account Number: " + accountNumber + "\n\n"
                + "You can now log in using the password you created "
                + "during registration.\n\n"
                + "Thank you for choosing Northstar Bank.\n\n"
                + "Regards,\n"
                + "Northstar Bank";

        sendEmail(recipient, subject, body);
    }
}
