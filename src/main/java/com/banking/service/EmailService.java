
package com.banking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendEmail(String recipient, String subject, String body) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);

        mailSender.send(message);
    }

    public void sendRegistrationOtp(String recipient, String otp) {

        String subject = "Nosthstar Bank - Email Verification";

        String body = String.format("Hello, Thank you for registering with Northstar Bank. Your email verification OTP is: %s This OTP is valid for 5 minutes. Do not share this code with anyone. After email verification, your account application will be submitted for admin review. Regards, Northstar Bank", otp);

        sendEmail(recipient, subject, body);
    }
    public void sendPasswordSetupOtp(String recipient, String otp) {

        String subject = "Northstar Bank - Set Your Account Password";

        String body = String.format("Hello, Your bank account application has been approved! To activate your account, please set your login password using the following OTP: %s This OTP is valid for 10 minutes. Do not share this code with anyone. Regards, Northstar Bank ", otp);

        sendEmail(recipient, subject, body);
    }
    public void sendApplicationSubmittedEmail(String recipient) {

        String subject = "Northstar Bank - Application Received";

        String body = "Hello, Your bank account application has been successfully submitted. Our admin team will review your application. You will receive another email once a decision has been made. Thank you for choosing Northstar Bank. Regards, Northstar Bank ";

        sendEmail(recipient, subject, body);
    }
    public void sendApplicationRejectedEmail(
            String recipient,
            String rejectionReason) {

        String subject = "Northstar Bank - Application Update";

        String body = String.format("Hello, We regret to inform you that your bank account application has been rejected. Reason for rejection: %s If you have questions, please contact our support team. Regards, Northstar Bank ", rejectionReason);

        sendEmail(recipient, subject, body);
    }
}
