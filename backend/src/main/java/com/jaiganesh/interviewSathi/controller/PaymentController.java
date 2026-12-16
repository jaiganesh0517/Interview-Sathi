package com.jaiganesh.interviewSathi.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jaiganesh.interviewSathi.dtos.CreateOrderRequest;
import com.jaiganesh.interviewSathi.dtos.CreateOrderResponse;
import com.jaiganesh.interviewSathi.dtos.PackDto;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentRequest;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentResponse;
import com.jaiganesh.interviewSathi.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/packs")
    public List<PackDto> packs() {
        return paymentService.packs();
    }

    @PostMapping("/orders")
    public CreateOrderResponse createOrder(@Valid @RequestBody CreateOrderRequest req,
                                           Authentication auth) {
        return paymentService.createOrder(auth.getName(), req);
    }

    @PostMapping("/verify")
    public VerifyPaymentResponse verify(@Valid @RequestBody VerifyPaymentRequest req,
                                        Authentication auth) {
        return paymentService.verify(auth.getName(), req);
    }
}
