package com.paystock.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull Long orderId,
        @NotNull String customerId,
        @NotNull BigDecimal amount,
        @NotBlank String idempotencyKey
) {}
