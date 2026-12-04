package com.portfolio.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/tickets/{ticketId}/comments.
 */
public record CommentRequest(@NotBlank @Size(max = 2000) String text) {
}
