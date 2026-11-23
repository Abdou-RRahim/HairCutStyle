package com.haircutstyle.availability.exception;

public class SlotExpiredException extends RuntimeException {

    public SlotExpiredException(String message) {
        super(message);
    }
}
