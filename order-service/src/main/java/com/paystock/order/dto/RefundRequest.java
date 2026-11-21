package com.paystock.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RefundRequest(
        @NotNull Long orderId,
        @NotBlank String idempotencyKey
) {}
