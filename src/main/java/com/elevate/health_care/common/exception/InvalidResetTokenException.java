package com.elevate.health_care.common.exception;

public class InvalidResetTokenException extends RuntimeException {

    public InvalidResetTokenException() {
        super("Invalid or expired reset token. Please request a new one.");
    }

    public InvalidResetTokenException(String message) {
        super(message);
    }
}
