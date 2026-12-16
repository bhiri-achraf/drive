package com.drive.drive.common.exception;

// 413: the upload is bigger than what the owner's storage has left
public class PayloadTooLargeException extends RuntimeException {
    public PayloadTooLargeException(String message) {
        super(message);
    }
}
