package com.fintechnes.payment_engine.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fintechnes.payment_engine.service.PaymentService;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    
    private final PaymentService paymentService;

    PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/pay")
    public ResponseEntity<?> pay(@RequestBody Map<String,Object> request, Authentication authentication) {
        String idempotencyKey = request.get("idempotencyKey").toString();
        String contractNumber = request.get("contractNumber").toString();
        int installment = Integer.parseInt(request.get("installmentNumber").toString());

        return ResponseEntity.ok(
            paymentService.processPayment(idempotencyKey, contractNumber, installment, authentication.getName())
        );
    }
    
}
