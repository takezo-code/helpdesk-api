package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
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

    /**
     * Same rule as Ticket.isVisibleTo, but executed by the database, so pagination
     * and totals only count the tickets the user is allowed to see.
     */
    public static Specification<Ticket> visibleTo(User user) {
        return switch (user.getRole()) {
            case ADMIN -> Specification.unrestricted();
            case CUSTOMER -> (root, query, cb) -> cb.equal(root.get("customer").get("id"), user.getId());
            case TECHNICIAN -> (root, query, cb) -> cb.or(
                    cb.isNull(root.get("technician")),
                    cb.equal(root.get("technician").get("id"), user.getId()));
        };
    }
}
