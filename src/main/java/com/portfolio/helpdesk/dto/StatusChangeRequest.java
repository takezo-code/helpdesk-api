package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Body of PATCH /api/tickets/{id}/status.
 */
public record StatusChangeRequest(@NotNull TicketStatus status) {
}
