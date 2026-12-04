package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * What the API returns for a ticket. Separate from the entity so that database changes
 * do not break API clients, and lazy relations are never serialized by accident.
 *
 * @param totalServiceMinutes minutes from opening to closing; null while the ticket is not closed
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
        LocalDateTime closedAt,
        Long totalServiceMinutes) {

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
                ticket.getClosedAt(),
                ticket.totalServiceTime().map(Duration::toMinutes).orElse(null));
    }
}
