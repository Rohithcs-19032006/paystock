package com.paystock.order.exception;

public class OrderNotFoundException extends ApplicationException {
    public OrderNotFoundException(String message) {
        super("ORDER_NOT_FOUND", message);
    }
}
