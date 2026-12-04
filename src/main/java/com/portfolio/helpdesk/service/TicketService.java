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

    /** Both filters are optional: null means "do not filter by this field". */
    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> findAll(TicketStatus status, Priority priority, Pageable pageable) {
        Specification<Ticket> spec = Specification.unrestricted();
        if (status != null) {
            spec = spec.and(TicketSpecifications.hasStatus(status));
        }
        if (priority != null) {
            spec = spec.and(TicketSpecifications.hasPriority(priority));
        }
        return PageResponse.from(ticketRepository.findAll(spec, pageable).map(TicketResponse::from));
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(Long id) {
        return TicketResponse.from(getTicket(id));
    }

    /**
     * No save() call needed: inside a transaction, JPA tracks changes to loaded entities
     * ("dirty checking") and writes them to the database on commit.
     */
    @Transactional
    public TicketResponse update(Long id, TicketRequest request) {
        Ticket ticket = getTicket(id);
        ticket.updateDetails(request.title().trim(), request.description().trim(), request.priority());
        return TicketResponse.from(ticket);
    }

    /**
     * The entity validates the transition; the service records it in the history.
     * Both happen in the same transaction: either both are saved or neither is.
     */
    @Transactional
    public TicketResponse changeStatus(Long id, TicketStatus newStatus, User currentUser) {
        Ticket ticket = getTicket(id);
        TicketStatus previous = ticket.changeStatus(newStatus);
        statusHistoryRepository.save(new StatusHistory(ticket, previous, newStatus, currentUser));
        return TicketResponse.from(ticket);
    }

    /** 404 if the user does not exist; 422 (from the entity) if the user is not a TECHNICIAN. */
    @Transactional
    public TicketResponse assignTechnician(Long id, Long technicianId) {
        Ticket ticket = getTicket(id);
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new ResourceNotFoundException("User", technicianId));
        ticket.assignTechnician(technician);
        return TicketResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getHistory(Long id) {
        ensureTicketExists(id);
        return statusHistoryRepository.findByTicketIdOrderByChangedAtAscIdAsc(id).stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    @Transactional
    public void delete(Long id) {
        ticketRepository.delete(getTicket(id));
    }

    private Ticket getTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }

    private void ensureTicketExists(Long id) {
        if (!ticketRepository.existsById(id)) {
            throw new ResourceNotFoundException("Ticket", id);
        }
    }
}
