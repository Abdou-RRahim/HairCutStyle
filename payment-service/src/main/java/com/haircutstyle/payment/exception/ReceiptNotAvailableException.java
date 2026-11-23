package com.haircutstyle.payment.exception;

public class ReceiptNotAvailableException extends RuntimeException {

    public ReceiptNotAvailableException(String message) {
        super(message);
    }
}