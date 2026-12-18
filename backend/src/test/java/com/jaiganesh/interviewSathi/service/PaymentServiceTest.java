package com.jaiganesh.interviewSathi.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.jaiganesh.interviewSathi.dtos.CreateOrderRequest;
import com.jaiganesh.interviewSathi.dtos.CreateOrderResponse;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentRequest;
import com.jaiganesh.interviewSathi.dtos.VerifyPaymentResponse;
import com.jaiganesh.interviewSathi.exception.*;
import com.jaiganesh.interviewSathi.model.*;
import com.jaiganesh.interviewSathi.repo.CreditLedgerRepository;
import com.jaiganesh.interviewSathi.repo.PaymentRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;

import com.jaiganesh.interviewSathi.security.RazorpayGateway;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock UserRepository users;
    @Mock PaymentRepository payments;
    @Mock CreditLedgerRepository ledger;
    @Mock RazorpayGateway gateway;
    @InjectMocks PaymentService service;

    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        alice = user(1L, "alice@test.com");
        bob = user(2L, "bob@test.com");
    }

    private User user(Long id, String email) {
        User u = new User();
        u.setUserName("Test");
        u.setEmailId(email);
        ReflectionTestUtils.setField(u, "userId", id);   // id is normally set by the database
        return u;
    }

    private Payment pendingPayment(User owner, String orderId) {
        Payment p = new Payment();
        p.setUser(owner);
        p.setRazorpayOrderId(orderId);
        p.setPackId("starter");
        p.setCredits(5);
        p.setAmountPaise(9900);
        p.setStatus(PaymentStatus.CREATED);
        return p;
    }

    private byte[] webhook(String event, String orderId, long amountPaid) {
        String json = "{\"event\":\"" + event + "\",\"payload\":{"
                + "\"order\":{\"entity\":{\"id\":\"" + orderId + "\",\"amount_paid\":" + amountPaid + "}},"
                + "\"payment\":{\"entity\":{\"id\":\"pay_1\"}}}}";
        return json.getBytes(StandardCharsets.UTF_8);
    }

    // ---------- verify (browser checkout) ----------

    @Test
    void verify_validSignature_creditsOnceAndWritesLedger() {
        Payment p = pendingPayment(alice, "order_1");
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));
        when(gateway.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(users.findCredits(1L)).thenReturn(8);

        VerifyPaymentResponse res = service.verify("alice@test.com",
                new VerifyPaymentRequest("order_1", "pay_1", "sig"));

        assertEquals(PaymentStatus.PAID, p.getStatus());
        assertEquals("pay_1", p.getRazorpayPaymentId());
        assertEquals(8, res.creditsLeft());
        verify(users).addCredits(1L, 5);

        ArgumentCaptor<CreditLedger> captor = ArgumentCaptor.forClass(CreditLedger.class);
        verify(ledger).save(captor.capture());
        assertEquals(5, captor.getValue().getDelta());
        assertEquals(LedgerReason.PURCHASE, captor.getValue().getReason());
        assertEquals("order_1", captor.getValue().getReference());
    }

    @Test
    void verify_alreadyPaid_doesNotCreditAgain() {
        Payment p = pendingPayment(alice, "order_1");
        p.setStatus(PaymentStatus.PAID);
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));
        when(gateway.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(users.findCredits(1L)).thenReturn(8);

        service.verify("alice@test.com", new VerifyPaymentRequest("order_1", "pay_1", "sig"));

        verify(users, never()).addCredits(anyLong(), anyInt());
        verify(ledger, never()).save(any());
    }

    @Test
    void verify_invalidSignature_rejectedAndNothingCredited() {
        Payment p = pendingPayment(alice, "order_1");
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));
        when(gateway.isValidPaymentSignature("order_1", "pay_1", "fake")).thenReturn(false);

        assertThrows(InvalidRequestException.class, () ->
                service.verify("alice@test.com", new VerifyPaymentRequest("order_1", "pay_1", "fake")));

        assertEquals(PaymentStatus.CREATED, p.getStatus());
        verify(users, never()).addCredits(anyLong(), anyInt());
    }

    @Test
    void verify_someoneElsesOrder_isNotFound() {
        Payment bobsPayment = pendingPayment(bob, "order_1");
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(bobsPayment));

        assertThrows(ResourceNotFoundException.class, () ->
                service.verify("alice@test.com", new VerifyPaymentRequest("order_1", "pay_1", "sig")));

        verifyNoInteractions(gateway);
    }

    // ---------- createOrder ----------

    @Test
    void createOrder_unknownPack_rejectedWithoutCallingRazorpay() {
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));

        assertThrows(InvalidRequestException.class, () ->
                service.createOrder("alice@test.com", new CreateOrderRequest("hacked")));

        verifyNoInteractions(gateway);
        verify(payments, never()).save(any());
    }

    @Test
    void createOrder_chargesTheServerPrice() {
        CreditPack pack = CreditPack.STARTER;
        when(users.findByEmailId("alice@test.com")).thenReturn(Optional.of(alice));
        when(gateway.createOrder(eq(pack.getAmountPaise()), anyString())).thenReturn("order_1");
        when(gateway.getKeyId()).thenReturn("rzp_test_x");

        CreateOrderResponse res = service.createOrder("alice@test.com", new CreateOrderRequest("starter"));

        assertEquals("order_1", res.orderId());
        assertEquals(pack.getAmountPaise(), res.amountPaise());

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(captor.capture());
        assertEquals(pack.getCredits(), captor.getValue().getCredits());
        assertEquals(PaymentStatus.CREATED, captor.getValue().getStatus());
    }

    // ---------- webhook (Razorpay calls us) ----------

    @Test
    void webhook_badSignature_rejectedBeforeAnythingElse() {
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("bad"))).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () ->
                service.handleWebhook(webhook("order.paid", "order_1", 9900), "bad"));

        verifyNoInteractions(payments, users, ledger);
    }

    @Test
    void webhook_orderPaid_creditsOnce() {
        Payment p = pendingPayment(alice, "order_1");
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));

        service.handleWebhook(webhook("order.paid", "order_1", 9900), "sig");

        assertEquals(PaymentStatus.PAID, p.getStatus());
        verify(users).addCredits(1L, 5);
        verify(ledger).save(any(CreditLedger.class));
    }

    @Test
    void webhook_deliveredTwice_creditsOnlyOnce() {
        Payment p = pendingPayment(alice, "order_1");
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));

        service.handleWebhook(webhook("order.paid", "order_1", 9900), "sig");
        service.handleWebhook(webhook("order.paid", "order_1", 9900), "sig");

        verify(users, times(1)).addCredits(1L, 5);
        verify(ledger, times(1)).save(any(CreditLedger.class));
    }

    @Test
    void webhook_amountMismatch_creditsNothing() {
        Payment p = pendingPayment(alice, "order_1");
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);
        when(payments.findByOrderIdForUpdate("order_1")).thenReturn(Optional.of(p));

        service.handleWebhook(webhook("order.paid", "order_1", 100), "sig");

        assertEquals(PaymentStatus.CREATED, p.getStatus());
        verify(users, never()).addCredits(anyLong(), anyInt());
    }

    @Test
    void webhook_unknownOrder_isIgnoredWithoutError() {
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);
        when(payments.findByOrderIdForUpdate("order_x")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.handleWebhook(webhook("order.paid", "order_x", 9900), "sig"));

        verify(users, never()).addCredits(anyLong(), anyInt());
    }

    @Test
    void webhook_otherEvent_isIgnored() {
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);

        assertDoesNotThrow(() -> service.handleWebhook(webhook("payment.failed", "order_1", 9900), "sig"));

        verifyNoInteractions(payments);
    }

    @Test
    void webhook_malformedJson_isRejected() {
        when(gateway.isValidWebhookSignature(any(byte[].class), eq("sig"))).thenReturn(true);

        assertThrows(InvalidRequestException.class, () ->
                service.handleWebhook("not json".getBytes(StandardCharsets.UTF_8), "sig"));
    }
}