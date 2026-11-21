package com.paystock.order.dto;

import java.time.LocalDateTime;

public record ApiError(
        String code,
        String message,
        String correlationId,
        LocalDateTime timestamp
) {}
