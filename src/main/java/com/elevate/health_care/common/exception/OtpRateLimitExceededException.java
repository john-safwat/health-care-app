package com.elevate.health_care.common.exception;

public class OtpRateLimitExceededException extends RuntimeException {

    public OtpRateLimitExceededException() {
        super("Too many OTP attempts. Please request a new code.");
    }

    public OtpRateLimitExceededException(String message) {
        super(message);
    }
}
