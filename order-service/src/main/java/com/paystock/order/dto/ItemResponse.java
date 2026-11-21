package com.paystock.order.dto;

import java.math.BigDecimal;

public record ItemResponse(
        Long productId,
        String productName,
        BigDecimal unitPrice,
        Integer quantity
) {}
