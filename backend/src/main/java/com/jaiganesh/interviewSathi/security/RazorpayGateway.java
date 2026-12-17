package com.jaiganesh.interviewSathi.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.jaiganesh.interviewSathi.exception.PaymentGatewayException;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

@Component
public class RazorpayGateway {

    private final RazorpayClient client;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;

    public RazorpayGateway(@Value("${app.razorpay.key-id}") String keyId,
                           @Value("${app.razorpay.key-secret}") String keySecret,
                           @Value("${app.razorpay.webhook-secret}") String webhookSecret)
            throws RazorpayException {
        this.client = new RazorpayClient(keyId, keySecret);
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
    }

    public String getKeyId() { return keyId; }

    public String createOrder(long amountPaise, String receipt) {
        try {
            JSONObject req = new JSONObject();
            req.put("amount", amountPaise);
            req.put("currency", "INR");
            req.put("receipt", receipt);
            Order order = client.orders.create(req);
            String id = order.get("id");
            return id;
        } catch (RazorpayException e) {
            throw new PaymentGatewayException("Payment service is unavailable. Please try again.", e);
        }
    }

    /** Checkout signature: HMAC-SHA256("order_id|payment_id") with the API key secret. */
    public boolean isValidPaymentSignature(String orderId, String paymentId, String signature) {
        byte[] data = (orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8);
        return matches(keySecret, data, signature);
    }

    /** Webhook signature: HMAC-SHA256(raw body) with the webhook secret. */
    public boolean isValidWebhookSignature(byte[] rawBody, String signature) {
        return matches(webhookSecret, rawBody, signature);
    }

    private boolean matches(String secret, byte[] data, String signature) {
        if (signature == null) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(mac.doFinal(data));
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not verify signature", e);
        }
    }
}