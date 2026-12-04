package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.StatusHistory;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.PageResponse;
import com.portfolio.helpdesk.dto.StatusHistoryResponse;
import com.portfolio.helpdesk.dto.TicketRequest;
import com.portfolio.helpdesk.dto.TicketResponse;
import com.portfolio.helpdesk.exception.ResourceNotFoundException;
import com.portfolio.helpdesk.repository.StatusHistoryRepository;
import com.portfolio.helpdesk.repository.TicketRepository;
import com.portfolio.helpdesk.repository.TicketSpecifications;
import com.portfolio.helpdesk.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Ticket use cases. Returns DTOs (not entities): the conversion happens here, inside the
 * transaction, because lazy relations (customer, technician) can only be read while it is open.
 *
 * Role checks ("only technicians change status") are in SecurityConfig. Visibility checks
 * ("this customer can only see their own tickets") depend on the ticket data, so they are here.
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final UserRepository userRepository;

    public TicketService(TicketRepository ticketRepository,
                         StatusHistoryRepository statusHistoryRepository,
                         UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.userRepository = userRepository;
    }

    /** The logged-in user becomes the ticket's customer. */
    @Transactional
    public TicketResponse create(TicketRequest request, User currentUser) {
        Ticket ticket = new Ticket(request.title().trim(), request.description().trim(),
                request.priority(), currentUser);
        return TicketResponse.from(ticketRepository.save(ticket));
    }

    /**
     * Always restricted to what the user can see; status and priority filters are optional
     * (null means "do not filter by this field").
     */
    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> findAll(TicketStatus status, Priority priority,
                                                Pageable pageable, User currentUser) {
        Specification<Ticket> spec = TicketSpecifications.visibleTo(currentUser);
        if (status != null) {
            spec = spec.and(TicketSpecifications.hasStatus(status));
        }
        if (priority != null) {
            spec = spec.and(TicketSpecifications.hasPriority(priority));
        }
        return PageResponse.from(ticketRepository.findAll(spec, pageable).map(TicketResponse::from));
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(Long id, User currentUser) {
        return TicketResponse.from(getVisibleTicket(id, currentUser));
    }

    /**
     * No save() call needed: inside a transaction, JPA tracks changes to loaded entities
     * ("dirty checking") and writes them to the database on commit.
     */
    @Transactional
    public TicketResponse update(Long id, TicketRequest request, User currentUser) {
        Ticket ticket = getVisibleTicket(id, currentUser);
        ticket.updateDetails(request.title().trim(), request.description().trim(), request.priority());
        return TicketResponse.from(ticket);
    }

    /**
     * The entity validates the transition; the service records it in the history.
     * Both happen in the same transaction: either both are saved or neither is.
     */
    @Transactional
    public TicketResponse changeStatus(Long id, TicketStatus newStatus, User currentUser) {
        Ticket ticket = getVisibleTicket(id, currentUser);
        TicketStatus previous = ticket.changeStatus(newStatus);
        statusHistoryRepository.save(new StatusHistory(ticket, previous, newStatus, currentUser));
        return TicketResponse.from(ticket);
    }

    /** 404 if the user does not exist; 422 (from the entity) if the user is not a TECHNICIAN. */
    @Transactional
    public TicketResponse assignTechnician(Long id, Long technicianId, User currentUser) {
        Ticket ticket = getVisibleTicket(id, currentUser);
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("User", technicianId));
        ticket.assignTechnician(technician);
        return TicketResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getHistory(Long id, User currentUser) {
        getVisibleTicket(id, currentUser);
        return statusHistoryRepository.findByTicketIdOrderByChangedAtAscIdAsc(id).stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    /** Only admins reach this method (SecurityConfig), and admins see every ticket. */
    @Transactional
    public void delete(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
        ticketRepository.delete(ticket);
    }

    /**
     * A ticket the user cannot see answers 404, exactly like a ticket that does not exist.
     * A 403 would confirm to the user that the id exists.
     */
    private Ticket getVisibleTicket(Long id, User currentUser) {
        return ticketRepository.findById(id)
                .filter(ticket -> ticket.isVisibleTo(currentUser))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }
}
