package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;

import java.time.LocalDateTime;

/**
 * What the API returns for a ticket. Separate from the entity so that database changes
 * do not break API clients, and lazy relations are never serialized by accident.
 */
public record TicketResponse(
        Long id,
        String title,
        String description,
        Priority priority,
        TicketStatus status,
        UserSummary customer,
        UserSummary technician,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime closedAt) {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getPriority(),
                ticket.getStatus(),
                UserSummary.from(ticket.getCustomer()),
                UserSummary.from(ticket.getTechnician()),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getClosedAt());
    }
}
