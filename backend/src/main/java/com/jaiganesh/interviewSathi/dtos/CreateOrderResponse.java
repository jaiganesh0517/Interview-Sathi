package com.jaiganesh.interviewSathi.dtos;

public record CreateOrderResponse(String orderId, long amountPaise, String currency,
        String keyId, String packLabel) {

}
