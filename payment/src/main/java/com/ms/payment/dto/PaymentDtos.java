package com.ms.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public class PaymentDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreatePaymentOrderRequest {
        private Long orderId;
        private BigDecimal amount;
        private String customerEmail;
        private String customerId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreatePaymentOrderResponse {
        private String razorpayOrderId;
        private BigDecimal amount;
        private String currency;
    }

    // Webhook payload from Razorpay
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RazorpayWebhookPayload {
        private String event;       // payment.captured or payment.failed
        private WebhookPayload payload;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public static class WebhookPayload {
            private PaymentEntity payment;

            @Data
            @NoArgsConstructor
            @AllArgsConstructor
            public static class PaymentEntity {
                private PaymentItem entity;

                @Data
                @NoArgsConstructor
                @AllArgsConstructor
                public static class PaymentItem {
                    private String id;            // razorpay payment id
                    private String order_id;      // razorpay order id
                    private Long amount;          // in paise
                    private String currency;
                    private String status;
                    private String email;
                    private String error_code;
                    private String error_description;
                }
            }
        }
    }

    // Kafka event published on payment success/failure
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentSuccessEvent {
        private Long orderId;
        private String customerId;
        private String customerEmail;
        private BigDecimal amount;
        private String razorpayOrderId;
        private String razorpayPaymentId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentFailedEvent {
        private Long orderId;
        private String customerId;
        private String customerEmail;
        private BigDecimal amount;
        private String razorpayOrderId;
        private String failureReason;
    }
}