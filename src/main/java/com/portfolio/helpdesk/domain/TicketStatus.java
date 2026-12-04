package com.portfolio.helpdesk.domain;

/**
 * Life cycle of a ticket: OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED.
 * The allowed transitions are enforced in phase 4.
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}
