package com.portfolio.helpdesk.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Body of PATCH /api/tickets/{id}/technician.
 */
public record AssignTechnicianRequest(@NotNull Long technicianId) {
}
