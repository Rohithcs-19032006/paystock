package com.paystock.order.exception;

public class PaymentFailedException extends ApplicationException {
    public PaymentFailedException(String message) {
        super("PAYMENT_FAILED", message);
    }

    public PaymentFailedException(String message, Throwable cause) {
        super("PAYMENT_FAILED", message, cause);
    }
}
