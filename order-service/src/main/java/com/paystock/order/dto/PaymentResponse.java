package com.paystock.order.dto;

public record PaymentResponse(
        String paymentId,
        String status
) {}
