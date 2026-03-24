package com.ms.notification.service;

import com.ms.notification.dto.PaymentDtos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendPaymentSuccessEmail(PaymentDtos.PaymentSuccessEvent event) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(event.getCustomerEmail());
            message.setSubject("Payment Successful - Order #" + event.getOrderId());
            message.setText(
                    "Hi,\n\n" +
                            "Your payment of ₹" + event.getAmount() + " for Order #" + event.getOrderId() +
                            " was successful!\n\n" +
                            "Payment ID: " + event.getRazorpayPaymentId() + "\n\n" +
                            "Thank you for your order!\n\nTeam Ecom"
            );
            mailSender.send(message);
            log.info("Payment success email sent to {}", event.getCustomerEmail());
        } catch (Exception e) {
            log.error("Failed to send payment success email to {}: {}", event.getCustomerEmail(), e.getMessage());
        }
    }

    public void sendPaymentFailedEmail(PaymentDtos.PaymentFailedEvent event) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(event.getCustomerEmail());
            message.setSubject("Payment Failed - Order #" + event.getOrderId());
            message.setText(
                    "Hi,\n\n" +
                            "Unfortunately, your payment of ₹" + event.getAmount() +
                            " for Order #" + event.getOrderId() + " has failed.\n\n" +
                            "Reason: " + event.getReason() + "\n\n" +
                            "Please try again.\n\nTeam Ecom"
            );
            mailSender.send(message);
            log.info("Payment failed email sent to {}", event.getCustomerEmail());
        } catch (Exception e) {
            log.error("Failed to send payment failed email to {}: {}", event.getCustomerEmail(), e.getMessage());
        }
    }
}