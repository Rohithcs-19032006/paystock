package com.paystock.order.dto;

import jakarta.validation.constraints.NotNull;

public record StockUpdateRequest(
        @NotNull Integer stock
) {}
