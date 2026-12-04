package com.portfolio.helpdesk.exception;

/**
 * Thrown when someone tries to change or comment on a CLOSED ticket.
 */
public class TicketClosedException extends BusinessRuleException {

    public TicketClosedException(Long ticketId) {
        super("Ticket " + ticketId + " is closed and cannot be changed");
    }
}
