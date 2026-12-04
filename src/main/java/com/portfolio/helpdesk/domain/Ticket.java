package com.portfolio.helpdesk.domain;

import com.portfolio.helpdesk.exception.InvalidStatusTransitionException;
import com.portfolio.helpdesk.exception.InvalidTechnicianException;
import com.portfolio.helpdesk.exception.TicketClosedException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * A support request. Mapped to the "tickets" table (created in V3).
 *
 * There are no public setters: the ticket changes only through methods with a business meaning
 * (like {@link #updateDetails}), so the rules stay inside the class.
 */
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    /** LAZY: the user is only loaded from the database when the code actually uses it. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id")
    private User technician;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    protected Ticket() {
    }

    /** Every new ticket starts OPEN and without a technician. */
    public Ticket(String title, String description, Priority priority, User customer) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.customer = customer;
        this.status = TicketStatus.OPEN;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void updateDetails(String title, String description, Priority priority) {
        ensureNotClosed();
        this.title = title;
        this.description = description;
        this.priority = priority;
        touch();
    }

    /**
     * Moves the ticket to a new status, validating the transition.
     * Closing also records closedAt, which is used to calculate the total service time.
     *
     * @return the previous status (the service stores it in the history)
     */
    public TicketStatus changeStatus(TicketStatus newStatus) {
        ensureNotClosed();
        if (!status.canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(status, newStatus);
        }

        TicketStatus previous = this.status;
        this.status = newStatus;
        touch();
        if (newStatus == TicketStatus.CLOSED) {
            this.closedAt = this.updatedAt;
        }
        return previous;
    }

    /** Only users with role TECHNICIAN can be assigned. */
    public void assignTechnician(User technician) {
        ensureNotClosed();
        if (!technician.hasRole(Role.TECHNICIAN)) {
            throw new InvalidTechnicianException(technician.getId());
        }
        this.technician = technician;
        touch();
    }

    /**
     * Who can see (and therefore work on) this ticket:
     * ADMIN sees everything; CUSTOMER only their own tickets;
     * TECHNICIAN the tickets assigned to them and the ones nobody took yet.
     * The same rule exists as a database query in TicketSpecifications.visibleTo (used by the listing).
     */
    public boolean isVisibleTo(User user) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case CUSTOMER -> Objects.equals(customer.getId(), user.getId());
            case TECHNICIAN -> technician == null || Objects.equals(technician.getId(), user.getId());
        };
    }

    /** A CLOSED ticket is final: no edits, status changes, assignments or comments. */
    public void ensureNotClosed() {
        if (status == TicketStatus.CLOSED) {
            throw new TicketClosedException(id);
        }
    }

    /**
     * Time from opening to closing. Empty while the ticket is not closed.
     * Calculated (not stored) so it can never disagree with createdAt/closedAt.
     */
    public Optional<Duration> totalServiceTime() {
        return Optional.ofNullable(closedAt).map(closed -> Duration.between(createdAt, closed));
    }

    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public User getCustomer() {
        return customer;
    }

    public User getTechnician() {
        return technician;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }
}
