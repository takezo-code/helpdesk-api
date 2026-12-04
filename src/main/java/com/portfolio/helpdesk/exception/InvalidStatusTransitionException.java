package com.portfolio.helpdesk.exception;

import com.portfolio.helpdesk.domain.TicketStatus;

/**
 * Thrown when a status change is not allowed, e.g. OPEN -> CLOSED.
 */
public class InvalidStatusTransitionException extends BusinessRuleException {

    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("Invalid status transition: " + from + " -> " + to);
    }
}
