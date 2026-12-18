package com.jaiganesh.interviewSathi.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jaiganesh.interviewSathi.exception.GlobalExceptionHandler;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.exception.InvalidRequestException;
import com.jaiganesh.interviewSathi.service.PaymentService;

class PaymentWebhookControllerTest {

    private PaymentService paymentService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        paymentService = mock(PaymentService.class);
        mvc = MockMvcBuilders.standaloneSetup(new PaymentController(paymentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void webhookPassesTheRawBytesAndSignatureUnchanged() throws Exception {
        String body = "{\"event\":\"order.paid\",\"note\":\"\u20b999 pack\"}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        mvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "abc123")
                        .content(bytes))
                .andExpect(status().isOk());

        ArgumentCaptor<byte[]> captor = ArgumentCaptor.forClass(byte[].class);
        verify(paymentService).handleWebhook(captor.capture(), eq("abc123"));
        assertArrayEquals(bytes, captor.getValue());
    }

    @Test
    void missingSignatureHeaderGivesUnauthorized() throws Exception {
        doThrow(new InvalidCredentialsException("Invalid webhook signature"))
                .when(paymentService).handleWebhook(any(byte[].class), isNull());

        mvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void malformedPayloadGivesBadRequest() throws Exception {
        doThrow(new InvalidRequestException("Unexpected webhook payload"))
                .when(paymentService).handleWebhook(any(byte[].class), eq("sig"));

        mvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "sig")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}