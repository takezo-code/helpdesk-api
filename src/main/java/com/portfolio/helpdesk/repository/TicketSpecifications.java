package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import org.springframework.data.jpa.domain.Specification;

/**
 * Reusable WHERE conditions for ticket queries. Each method is one condition;
 * the service combines only the ones it needs with .and().
 */
public final class TicketSpecifications {

    private TicketSpecifications() {
    }

    public static Specification<Ticket> hasStatus(TicketStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Ticket> hasPriority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }
}
