package com.portfolio.helpdesk.exception;

/**
 * Thrown when a ticket is assigned to a user whose role is not TECHNICIAN.
 */
public class InvalidTechnicianException extends BusinessRuleException {

    public InvalidTechnicianException(Long userId) {
        super("User " + userId + " is not a technician");
    }
}
