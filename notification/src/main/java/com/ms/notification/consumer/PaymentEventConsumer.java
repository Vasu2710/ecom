package com.ms.notification.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ms.notification.dto.PaymentDtos;
import com.ms.notification.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment-success", groupId = "notification-group")
    public void handlePaymentSuccess(Object message) {
        try {
            log.info("Received payment success event: {}", message);
            PaymentDtos.PaymentSuccessEvent event =
                    objectMapper.convertValue(message, PaymentDtos.PaymentSuccessEvent.class);
            emailService.sendPaymentSuccessEmail(event);
        } catch (Exception e) {
            log.error("Error processing payment success event: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "payment-failed", groupId = "notification-group")
    public void handlePaymentFailed(Object message) {
        try {
            log.info("Received payment failed event: {}", message);
            PaymentDtos.PaymentFailedEvent event =
                    objectMapper.convertValue(message, PaymentDtos.PaymentFailedEvent.class);
            emailService.sendPaymentFailedEmail(event);
        } catch (Exception e) {
            log.error("Error processing payment failed event: {}", e.getMessage());
        }
    }
}