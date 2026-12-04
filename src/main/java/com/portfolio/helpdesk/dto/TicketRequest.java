package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body to create (POST) or edit (PUT) a ticket. Both operations accept the same fields,
 * so one record is enough. Status, customer and technician are NOT here: they change
 * only through their own endpoints (phase 4).
 */
public record TicketRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull Priority priority) {
}
