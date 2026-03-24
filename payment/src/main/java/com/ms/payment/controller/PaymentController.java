package com.ms.payment.controller;

import com.ms.payment.dto.PaymentDtos.CreatePaymentOrderRequest;
import com.ms.payment.dto.PaymentDtos.CreatePaymentOrderResponse;
import com.ms.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<CreatePaymentOrderResponse> createPaymentOrder(
            @RequestBody CreatePaymentOrderRequest request) {

        CreatePaymentOrderResponse response =
                paymentService.createPaymentOrder(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("X-Razorpay-Signature") String signature) {

        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}