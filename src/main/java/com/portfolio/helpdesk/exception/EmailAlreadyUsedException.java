package com.portfolio.helpdesk.exception;

/**
 * Thrown when someone tries to register with an email that already exists.
 */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String email) {
        super("Email already in use: " + email);
    }
}
