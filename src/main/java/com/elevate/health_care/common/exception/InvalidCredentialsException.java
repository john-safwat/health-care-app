package com.elevate.health_care.common.exception;

/**
 * Raised by {@code AuthService.login} for both "no such email" and "wrong password". A single
 * exception for both failure modes (mapped to {@code 401} with {@code auth.invalidCredentials}
 * by {@code HealthCareExceptionHandler}) ensures a failed login never reveals which side
 * failed — an attacker cannot enumerate accounts by distinguishing the two cases
 * (CLAUDE.md §10 / §11).
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }

    public InvalidCredentialsException(String message) {
        super(message);
    }
}