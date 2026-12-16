package com.jaiganesh.interviewSathi.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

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

        if (payment.getStatus() == PaymentStatus.CREATED) {      // credit only once
            payment.setStatus(PaymentStatus.PAID);
            payment.setRazorpayPaymentId(req.razorpayPaymentId());
            payment.setPaidAt(LocalDateTime.now());

            CreditLedger entry = new CreditLedger();
            entry.setUser(user);
            entry.setDelta(payment.getCredits());
            entry.setReason(LedgerReason.PURCHASE);
            entry.setReference(payment.getRazorpayOrderId());
            ledger.save(entry);

            users.addCredits(user.getUserId(), payment.getCredits());
        }

        return new VerifyPaymentResponse(payment.getCredits(), users.findCredits(user.getUserId()));
    }

    private User findUser(String email) {
        return users.findByEmailId(email)
                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
    }
}
