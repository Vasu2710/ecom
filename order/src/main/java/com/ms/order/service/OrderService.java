package com.ms.order.service;


import com.ms.order.dto.OrderDtos.*;
import com.ms.order.entity.Order;
import com.ms.order.exception.OrderNotFoundException;
import com.ms.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RestTemplate restTemplate;

    @Value("${kafka.topics.order-placed}")
    private String orderPlacedTopic;

    @Value("${payment.service.url}")
    private String paymentServiceUrl;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for customer: {}", request.getCustomerId());

        // 1. Persist order with PENDING status
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .customerEmail(request.getCustomerEmail())
                .productId(request.getProductId())
                .productName(request.getProductName())
                .quantity(request.getQuantity())
                .totalAmount(request.getTotalAmount())
                .build();

        order = orderRepository.save(order);

        // 2. Call Payment Service to create Razorpay order
        String razorpayOrderId = initiatePayment(order);
        order.setRazorpayOrderId(razorpayOrderId);
        order.setStatus(Order.OrderStatus.PAYMENT_INITIATED);
        order = orderRepository.save(order);

        // 3. Publish order-placed event to Kafka
        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .customerEmail(order.getCustomerEmail())
                .productId(order.getProductId())
                .productName(order.getProductName())
                .quantity(order.getQuantity())
                .totalAmount(order.getTotalAmount())
                .razorpayOrderId(razorpayOrderId)
                .build();

        kafkaTemplate.send(orderPlacedTopic, order.getId().toString(), event);
        log.info("Published order-placed event for orderId: {}", order.getId());

        return OrderResponse.from(order);
    }

    public OrderResponse getOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
        return OrderResponse.from(order);
    }

    public List<OrderResponse> getOrdersByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId)
                .stream()
                .map(OrderResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateOrderStatus(String razorpayOrderId, Order.OrderStatus status, String paymentId) {
        Order order = orderRepository.findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found for Razorpay ID: " + razorpayOrderId));

        order.setStatus(status);
        if (paymentId != null) {
            order.setRazorpayPaymentId(paymentId);
        }
        orderRepository.save(order);
        log.info("Updated order {} status to {}", order.getId(), status);
    }

    private String initiatePayment(Order order) {
        Map<String, Object> paymentRequest = new HashMap<>();
        paymentRequest.put("orderId", order.getId());
        paymentRequest.put("amount", order.getTotalAmount());
        paymentRequest.put("customerEmail", order.getCustomerEmail());
        paymentRequest.put("customerId", order.getCustomerId());

        try {
            @SuppressWarnings("unchecked")
            Map<String, String> response = restTemplate.postForObject(
                    paymentServiceUrl + "/api/payments/create-order",
                    paymentRequest,
                    Map.class
            );
            return response != null ? response.get("razorpayOrderId") : null;
        } catch (Exception e) {
            log.error("Failed to initiate payment for order {}: {}", order.getId(), e.getMessage());
            throw new RuntimeException("Payment initiation failed", e);
        }
    }
}
