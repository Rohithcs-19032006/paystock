package com.paystock.order.exception;

public class InvalidOrderStateException extends ApplicationException {
    public InvalidOrderStateException(String message) {
        super("INVALID_ORDER_STATE", message);
    }
}
