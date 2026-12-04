package com.portfolio.helpdesk.exception;

/**
 * Base class for "the request is valid, but the business rules do not allow it".
 * Every subclass becomes HTTP 422 (Unprocessable Content) in GlobalExceptionHandler.
 */
public abstract class BusinessRuleException extends RuntimeException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}
