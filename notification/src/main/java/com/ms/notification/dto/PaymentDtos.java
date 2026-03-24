package com.ms.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

public class PaymentDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentSuccessEvent {
        private String orderId;
        private String customerId;
        private String customerEmail;
        private String razorpayPaymentId;
        private Double amount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentFailedEvent {
        private String orderId;
        private String customerId;
        private String customerEmail;
        private String reason;
        private Double amount;
    }
}