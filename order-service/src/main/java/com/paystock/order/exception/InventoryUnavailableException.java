package com.paystock.order.exception;

public class InventoryUnavailableException extends ApplicationException {
    public InventoryUnavailableException(String message) {
        super("INVENTORY_UNAVAILABLE", message);
    }
}
