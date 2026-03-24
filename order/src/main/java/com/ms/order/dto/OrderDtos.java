package com.ms.order.dto;

import com.ms.order.entity.Order;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderDtos {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateOrderRequest {
        @NotBlank(message = "Customer ID is required")
        private String customerId;

        @NotBlank(message = "Customer email is required")
        @Email(message = "Invalid email format")
        private String customerEmail;

        @NotBlank(message = "Product ID is required")
        private String productId;

        @NotBlank(message = "Product name is required")
        private String productName;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        private BigDecimal totalAmount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderResponse {
        private Long id;
        private String customerId;
        private String customerEmail;
        private String productId;
        private String productName;
        private Integer quantity;
        private BigDecimal totalAmount;
        private Order.OrderStatus status;
        private String razorpayOrderId;
        private LocalDateTime createdAt;

        public static OrderResponse from(Order order) {
            return OrderResponse.builder()
                    .id(order.getId())
                    .customerId(order.getCustomerId())
                    .customerEmail(order.getCustomerEmail())
                    .productId(order.getProductId())
                    .productName(order.getProductName())
                    .quantity(order.getQuantity())
                    .totalAmount(order.getTotalAmount())
                    .status(order.getStatus())
                    .razorpayOrderId(order.getRazorpayOrderId())
                    .createdAt(order.getCreatedAt())
                    .build();
        }
    }

    // Kafka event published when an order is placed
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderPlacedEvent {
        private Long orderId;
        private String customerId;
        private String customerEmail;
        private String productId;
        private String productName;
        private Integer quantity;
        private BigDecimal totalAmount;
        private String razorpayOrderId;
    }
}