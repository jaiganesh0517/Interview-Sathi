package com.jaiganesh.interviewSathi.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.jaiganesh.interviewSathi.dtos.CreateOrderRequest;
import com.jaiganesh.interviewSathi.dtos.CreateOrderResponse;
import com.jaiganesh.interviewSathi.dtos.PackDto;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentRequest;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentResponse;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.exception.InvalidRequestException;
import com.jaiganesh.interviewSathi.exception.ResourceNotFoundException;
import com.jaiganesh.interviewSathi.model.CreditLedger;
import com.jaiganesh.interviewSathi.model.CreditPack;
import com.jaiganesh.interviewSathi.model.LedgerReason;
import com.jaiganesh.interviewSathi.model.Payment;
import com.jaiganesh.interviewSathi.model.PaymentStatus;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.CreditLedgerRepository;
import com.jaiganesh.interviewSathi.repo.PaymentRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;
import com.jaiganesh.interviewSathi.security.RazorpayGateway;


import jakarta.transaction.Transactional;

@Service
public class PaymentService {

    private final UserRepository users;
    private final PaymentRepository payments;
    private final CreditLedgerRepository ledger;
    private final RazorpayGateway gateway;
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    public PaymentService(UserRepository users, PaymentRepository payments,
                          CreditLedgerRepository ledger, RazorpayGateway gateway) {
        this.users = users;
        this.payments = payments;
        this.ledger = ledger;
        this.gateway = gateway;
    }

    public List<PackDto> packs() {
        return Arrays.stream(CreditPack.values())
                .map(p -> new PackDto(p.getId(), p.getLabel(), p.getCredits(), p.getAmountPaise()))
                .toList();
    }

    @Transactional
    public CreateOrderResponse createOrder(String email, CreateOrderRequest req) {
        User user = findUser(email);
        CreditPack pack = CreditPack.fromId(req.packId())
                .orElseThrow(() -> new InvalidRequestException("Unknown credit pack"));

        String receipt = "u" + user.getUserId() + "-" + System.currentTimeMillis();
        String orderId = gateway.createOrder(pack.getAmountPaise(), receipt);

        Payment p = new Payment();
        p.setUser(user);
        p.setRazorpayOrderId(orderId);
        p.setPackId(pack.getId());
        p.setCredits(pack.getCredits());
        p.setAmountPaise(pack.getAmountPaise());
        payments.save(p);

        return new CreateOrderResponse(orderId, pack.getAmountPaise(), "INR",
                gateway.getKeyId(), pack.getLabel());
    }

    @Transactional
    public VerifyPaymentResponse verify(String email, VerifyPaymentRequest req) {
        User user = findUser(email);

        Payment payment = payments.findByOrderIdForUpdate(req.razorpayOrderId())
                .filter(p -> p.getUser().getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (!gateway.isValidPaymentSignature(
                payment.getRazorpayOrderId(), req.razorpayPaymentId(), req.razorpaySignature())) {
            throw new InvalidRequestException("Payment verification failed");
        }

        creditIfPending(payment, req.razorpayPaymentId());
        return new VerifyPaymentResponse(payment.getCredits(), users.findCredits(user.getUserId()));
    }

    @Transactional
    public void handleWebhook(byte[] rawBody, String signature) {
        if (!gateway.isValidWebhookSignature(rawBody, signature)) {
            throw new InvalidCredentialsException("Invalid webhook signature");
        }

        try {
            JSONObject json = new JSONObject(new String(rawBody, StandardCharsets.UTF_8));
            if (!"order.paid".equals(json.optString("event"))) return;     

            JSONObject payload = json.getJSONObject("payload");
            JSONObject order = payload.getJSONObject("order").getJSONObject("entity");
            JSONObject pay = payload.getJSONObject("payment").getJSONObject("entity");

            String orderId = order.getString("id");
            String paymentId = pay.getString("id");
            long amountPaid = order.optLong("amount_paid", -1);

            Optional<Payment> found = payments.findByOrderIdForUpdate(orderId);
            if (found.isEmpty()) {
                log.warn("Webhook for unknown order {}", orderId);         
                return;
            }
            Payment payment = found.get();
            if (payment.getAmountPaise() != amountPaid) {
                log.error("Webhook amount mismatch for order {}: expected {}, got {}",
                        orderId, payment.getAmountPaise(), amountPaid);
                return;                                                   
            }
            creditIfPending(payment, paymentId);
        } catch (JSONException e) {
            throw new InvalidRequestException("Unexpected webhook payload");
        }
    }

    private void creditIfPending(Payment payment, String paymentId) {
        if (payment.getStatus() != PaymentStatus.CREATED) return;         

        payment.setStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(paymentId);
        payment.setPaidAt(LocalDateTime.now());

        CreditLedger entry = new CreditLedger();
        entry.setUser(payment.getUser());
        entry.setDelta(payment.getCredits());
        entry.setReason(LedgerReason.PURCHASE);
        entry.setReference(payment.getRazorpayOrderId());
        ledger.save(entry);

        users.addCredits(payment.getUser().getUserId(), payment.getCredits());
    }

    private User findUser(String email) {
        return users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
    }
}
