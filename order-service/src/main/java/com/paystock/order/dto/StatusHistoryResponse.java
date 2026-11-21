package com.paystock.order.dto;

import java.time.LocalDateTime;

public record StatusHistoryResponse(
        String status,
        LocalDateTime changedAt,
        String reason
) {}
