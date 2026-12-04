package com.portfolio.helpdesk.domain;

/**
 * Life cycle of a ticket.
 *
 * <pre>
 * OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED
 *              ^             |
 *              +-------------+   (reopen: the fix did not work)
 * </pre>
 *
 * The enum itself knows which transitions are valid, so the rule lives in one single place.
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    public boolean canTransitionTo(TicketStatus target) {
        return switch (this) {
            case OPEN -> target == IN_PROGRESS;
            case IN_PROGRESS -> target == RESOLVED;
            case RESOLVED -> target == CLOSED || target == IN_PROGRESS;
            case CLOSED -> false;
        };
    }
}
