package com.paystock.order.model;

public enum OrderStatus {
    PENDING,
    STOCK_RESERVED,
    CONFIRMED,
    REJECTED,
    PAYMENT_FAILED,
    CANCELLED
}
