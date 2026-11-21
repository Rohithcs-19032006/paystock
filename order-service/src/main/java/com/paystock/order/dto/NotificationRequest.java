package com.paystock.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NotificationRequest(
        Long orderId,
        String customerId,
        String eventType,
        String status,
        BigDecimal amount,
        LocalDateTime occurredAt
) {}
