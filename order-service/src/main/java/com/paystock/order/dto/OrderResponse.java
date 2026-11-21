package com.paystock.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerId,
        String status,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        List<ItemResponse> items,
        List<StatusHistoryResponse> statusHistory
) {}
