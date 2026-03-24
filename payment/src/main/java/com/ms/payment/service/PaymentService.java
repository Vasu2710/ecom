package com.ms.payment.service;


import com.ms.payment.dto.PaymentDtos.*;
import com.ms.payment.entity.Payment;
import com.ms.payment.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${razorpay.key-secret}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    @Value("${kafka.topics.payment-success}")
    private String paymentSuccessTopic;

    @Value("${kafka.topics.payment-failed}")
    private String paymentFailedTopic;

    /**
     * Creates a Razorpay order and persists a Payment record.
     * Called by Order Service via REST.
     */
    @Transactional
    public CreatePaymentOrderResponse createPaymentOrder(CreatePaymentOrderRequest request) {
        log.info("Creating Razorpay order for orderId: {}", request.getOrderId());

        try {
            // Razorpay expects amount in paise (1 INR = 100 paise)
            long amountInPaise = request.getAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .longValue();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "order_" + request.getOrderId());

            JSONObject notes = new JSONObject();
            notes.put("orderId", request.getOrderId().toString());
            notes.put("customerEmail", request.getCustomerEmail());
            orderRequest.put("notes", notes);

            Order razorpayOrder = razorpayClient.orders.create(orderRequest);
            String razorpayOrderId = razorpayOrder.get("id");

            // Persist payment record
            Payment payment = Payment.builder()
                    .orderId(request.getOrderId())
                    .customerId(request.getCustomerId())
                    .customerEmail(request.getCustomerEmail())
                    .amount(request.getAmount())
                    .razorpayOrderId(razorpayOrderId)
                    .status(Payment.PaymentStatus.CREATED)
                    .build();

            paymentRepository.save(payment);

            log.info("Razorpay order created: {}", razorpayOrderId);

            return CreatePaymentOrderResponse.builder()
                    .razorpayOrderId(razorpayOrderId)
                    .amount(request.getAmount())
                    .currency("INR")
                    .build();

        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order: {}", e.getMessage());
            throw new RuntimeException("Razorpay order creation failed", e);
        }
    }

    /**
     * Handles Razorpay webhook — verifies signature and processes payment outcome.
     */
    @Transactional
    public void handleWebhook(String payload, String signature) {
        log.info("Received Razorpay webhook");

        // Verify webhook signature
        if (!verifyWebhookSignature(payload, signature)) {
            log.warn("Invalid webhook signature — ignoring");
            throw new RuntimeException("Invalid webhook signature");
        }

        JSONObject jsonPayload = new JSONObject(payload);
        String event = jsonPayload.getString("event");
        JSONObject paymentEntity = jsonPayload
                .getJSONObject("payload")
                .getJSONObject("payment")
                .getJSONObject("entity");

        String razorpayOrderId = paymentEntity.getString("order_id");
        String razorpayPaymentId = paymentEntity.getString("id");

        Payment payment = paymentRepository.findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for order: " + razorpayOrderId));

        if ("payment.captured".equals(event)) {
            handlePaymentSuccess(payment, razorpayPaymentId);
        } else if ("payment.failed".equals(event)) {
            String errorDescription = paymentEntity.optString("error_description", "Payment failed");
            handlePaymentFailure(payment, errorDescription);
        }
    }

    private void handlePaymentSuccess(Payment payment, String razorpayPaymentId) {
        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setRazorpayPaymentId(razorpayPaymentId);
        paymentRepository.save(payment);

        PaymentSuccessEvent event = PaymentSuccessEvent.builder()
                .orderId(payment.getOrderId())
                .customerId(payment.getCustomerId())
                .customerEmail(payment.getCustomerEmail())
                .amount(payment.getAmount())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(razorpayPaymentId)
                .build();

        kafkaTemplate.send(paymentSuccessTopic, payment.getOrderId().toString(), event);
        log.info("Published payment-success event for orderId: {}", payment.getOrderId());
    }

    private void handlePaymentFailure(Payment payment, String reason) {
        payment.setStatus(Payment.PaymentStatus.FAILED);
        payment.setFailureReason(reason);
        paymentRepository.save(payment);

        PaymentFailedEvent event = PaymentFailedEvent.builder()
                .orderId(payment.getOrderId())
                .customerId(payment.getCustomerId())
                .customerEmail(payment.getCustomerEmail())
                .amount(payment.getAmount())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .failureReason(reason)
                .build();

        kafkaTemplate.send(paymentFailedTopic, payment.getOrderId().toString(), event);
        log.info("Published payment-failed event for orderId: {}", payment.getOrderId());
    }

    private boolean verifyWebhookSignature(String payload, String signature) {
        try {
            return Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (RazorpayException e) {
            log.error("Webhook signature verification error: {}", e.getMessage());
            return false;
        }
    }
}