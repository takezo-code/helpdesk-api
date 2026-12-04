package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.StatusHistory;
import com.portfolio.helpdesk.domain.TicketStatus;

import java.time.LocalDateTime;

public record StatusHistoryResponse(
        TicketStatus fromStatus,
        TicketStatus toStatus,
        UserSummary changedBy,
        LocalDateTime changedAt) {

    public static StatusHistoryResponse from(StatusHistory history) {
        return new StatusHistoryResponse(history.getFromStatus(), history.getToStatus(),
                UserSummary.from(history.getChangedBy()), history.getChangedAt());
    }
}
