package com.portfolio.helpdesk.exception;

/**
 * Thrown when login fails. The message is the same for "unknown email" and "wrong password",
 * so an attacker cannot discover which emails are registered.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
