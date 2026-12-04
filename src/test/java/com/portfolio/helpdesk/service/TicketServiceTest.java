package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.StatusHistory;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.PageResponse;
import com.portfolio.helpdesk.dto.TicketRequest;
import com.portfolio.helpdesk.dto.TicketResponse;
import com.portfolio.helpdesk.exception.InvalidStatusTransitionException;
import com.portfolio.helpdesk.exception.InvalidTechnicianException;
import com.portfolio.helpdesk.exception.ResourceNotFoundException;
import com.portfolio.helpdesk.exception.TicketClosedException;
import com.portfolio.helpdesk.repository.StatusHistoryRepository;
import com.portfolio.helpdesk.repository.TicketRepository;
import com.portfolio.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static com.portfolio.helpdesk.TestUsers.admin;
import static com.portfolio.helpdesk.TestUsers.customer;
import static com.portfolio.helpdesk.TestUsers.technician;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private StatusHistoryRepository statusHistoryRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TicketService ticketService;

    private final User customer = customer(10L);
    private final User otherCustomer = customer(11L);
    private final User technician = technician(20L);
    private final User otherTechnician = technician(21L);
    private final User admin = admin(30L);

    private Ticket ticketOf(User owner) {
        return new Ticket("Title", "Description", Priority.LOW, owner);
    }

    private void givenTicket(Ticket ticket) {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
    }

    // ---------- create / update / delete ----------

    @Test
    void createOpensTicketForCurrentUserWithoutTechnician() {
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = ticketService.create(
                new TicketRequest("  Printer broken ", "It does not print", Priority.HIGH), customer);

        assertThat(response.title()).isEqualTo("Printer broken");
        assertThat(response.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(response.priority()).isEqualTo(Priority.HIGH);
        assertThat(response.customer().id()).isEqualTo(10L);
        assertThat(response.technician()).isNull();
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.closedAt()).isNull();
    }

    @Test
    void updateChangesDetailsAndUpdatedAt() {
        givenTicket(new Ticket("Old title", "Old description", Priority.LOW, customer));

        TicketResponse response = ticketService.update(1L,
                new TicketRequest("New title", "New description", Priority.MEDIUM), customer);

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(response.updatedAt()).isAfterOrEqualTo(response.createdAt());
    }

    @Test
    void findByIdThrowsWhenTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.findById(99L, admin))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Ticket not found: 99");
    }

    @Test
    void deleteThrowsWhenTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
        verify(ticketRepository, never()).delete(any(Ticket.class));
    }

    // ---------- visibility ----------

    @Test
    void customerSeesOwnTicket() {
        givenTicket(ticketOf(customer));

        assertThat(ticketService.findById(1L, customer).customer().id()).isEqualTo(10L);
    }

    @Test
    void customerDoesNotSeeTicketOfAnotherCustomer() {
        givenTicket(ticketOf(otherCustomer));

        assertThatThrownBy(() -> ticketService.findById(1L, customer))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Ticket not found: 1");
    }

    @Test
    void customerCannotEditTicketOfAnotherCustomer() {
        givenTicket(ticketOf(otherCustomer));

        assertThatThrownBy(() -> ticketService.update(1L, new TicketRequest("T", "D", Priority.HIGH), customer))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void technicianSeesUnassignedTicket() {
        givenTicket(ticketOf(customer));

        assertThat(ticketService.findById(1L, technician)).isNotNull();
    }

    @Test
    void technicianSeesTicketAssignedToThem() {
        Ticket ticket = ticketOf(customer);
        ticket.assignTechnician(technician);
        givenTicket(ticket);

        assertThat(ticketService.findById(1L, technician).technician().id()).isEqualTo(20L);
    }

    @Test
    void technicianDoesNotSeeTicketAssignedToAnotherTechnician() {
        Ticket ticket = ticketOf(customer);
        ticket.assignTechnician(otherTechnician);
        givenTicket(ticket);

        assertThatThrownBy(() -> ticketService.findById(1L, technician))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void adminSeesAnyTicket() {
        Ticket ticket = ticketOf(customer);
        ticket.assignTechnician(otherTechnician);
        givenTicket(ticket);

        assertThat(ticketService.findById(1L, admin)).isNotNull();
    }

    // ---------- status ----------

    @Test
    void changeStatusRecordsHistoryWithPreviousStatusAndUser() {
        givenTicket(ticketOf(customer));

        TicketResponse response = ticketService.changeStatus(1L, TicketStatus.IN_PROGRESS, technician);

        ArgumentCaptor<StatusHistory> history = ArgumentCaptor.forClass(StatusHistory.class);
        verify(statusHistoryRepository).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(history.getValue().getToStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(history.getValue().getChangedBy()).isSameAs(technician);
        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void invalidStatusChangeDoesNotRecordHistory() {
        givenTicket(ticketOf(customer));

        assertThatThrownBy(() -> ticketService.changeStatus(1L, TicketStatus.RESOLVED, technician))
                .isInstanceOf(InvalidStatusTransitionException.class);
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void technicianCannotChangeStatusOfTicketAssignedToAnotherTechnician() {
        Ticket ticket = ticketOf(customer);
        ticket.assignTechnician(otherTechnician);
        givenTicket(ticket);

        assertThatThrownBy(() -> ticketService.changeStatus(1L, TicketStatus.IN_PROGRESS, technician))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        verify(statusHistoryRepository, never()).save(any());
    }

    /** Builds a ticket already in the given status, walking through valid transitions. */
    private Ticket ticketIn(TicketStatus status) {
        Ticket ticket = ticketOf(customer);
        List<TicketStatus> path = switch (status) {
            case OPEN -> List.of();
            case IN_PROGRESS -> List.of(TicketStatus.IN_PROGRESS);
            case RESOLVED -> List.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
            case CLOSED -> List.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        };
        path.forEach(ticket::changeStatus);
        return ticket;
    }

    @ParameterizedTest(name = "{0} -> {1} is rejected")
    @CsvSource({
            "OPEN, OPEN",
            "OPEN, RESOLVED",
            "OPEN, CLOSED",
            "IN_PROGRESS, OPEN",
            "IN_PROGRESS, IN_PROGRESS",
            "IN_PROGRESS, CLOSED",
            "RESOLVED, OPEN",
            "RESOLVED, RESOLVED"
    })
    void rejectsEveryInvalidTransition(TicketStatus from, TicketStatus to) {
        Ticket ticket = ticketIn(from);
        givenTicket(ticket);

        assertThatThrownBy(() -> ticketService.changeStatus(1L, to, technician))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("Invalid status transition: " + from + " -> " + to);
        assertThat(ticket.getStatus()).isEqualTo(from);
        verify(statusHistoryRepository, never()).save(any());
    }

    @ParameterizedTest(name = "CLOSED -> {0} is rejected")
    @EnumSource(TicketStatus.class)
    void closedTicketRejectsAnyStatusChange(TicketStatus to) {
        givenTicket(ticketIn(TicketStatus.CLOSED));

        assertThatThrownBy(() -> ticketService.changeStatus(1L, to, technician))
                .isInstanceOf(TicketClosedException.class);
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void closingCalculatesTotalServiceTime() {
        givenTicket(ticketIn(TicketStatus.RESOLVED));

        TicketResponse response = ticketService.changeStatus(1L, TicketStatus.CLOSED, technician);

        assertThat(response.closedAt()).isNotNull();
        assertThat(response.totalServiceMinutes()).isNotNull().isGreaterThanOrEqualTo(0L);
    }

    @Test
    void reopeningResolvedTicketIsAllowed() {
        givenTicket(ticketIn(TicketStatus.RESOLVED));

        TicketResponse response = ticketService.changeStatus(1L, TicketStatus.IN_PROGRESS, technician);

        assertThat(response.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(response.totalServiceMinutes()).isNull();
    }

    @Test
    void closedTicketRejectsEdit() {
        givenTicket(ticketIn(TicketStatus.CLOSED));

        assertThatThrownBy(() -> ticketService.update(1L, new TicketRequest("T", "D", Priority.HIGH), customer))
                .isInstanceOf(TicketClosedException.class);
    }

    @Test
    void closedTicketRejectsAssignment() {
        givenTicket(ticketIn(TicketStatus.CLOSED));
        when(userRepository.findById(20L)).thenReturn(Optional.of(technician));

        assertThatThrownBy(() -> ticketService.assignTechnician(1L, 20L, admin))
                .isInstanceOf(TicketClosedException.class);
    }

    // ---------- listing ----------

    @Test
    void findAllMapsPageToResponse() {
        when(ticketRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ticketOf(customer)), PageRequest.of(0, 20), 1));

        PageResponse<TicketResponse> page = ticketService.findAll(TicketStatus.OPEN, Priority.LOW,
                PageRequest.of(0, 20), customer);

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content()).singleElement().extracting(TicketResponse::title).isEqualTo("Title");
    }

    // ---------- assignment ----------

    @Test
    void assignTechnicianSetsTechnician() {
        givenTicket(ticketOf(customer));
        when(userRepository.findById(20L)).thenReturn(Optional.of(technician));

        TicketResponse response = ticketService.assignTechnician(1L, 20L, admin);

        assertThat(response.technician().id()).isEqualTo(20L);
    }

    @Test
    void assignTechnicianRejectsUnknownUser() {
        givenTicket(ticketOf(customer));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.assignTechnician(1L, 99L, admin))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found: 99");
    }

    @Test
    void assignTechnicianRejectsCustomer() {
        givenTicket(ticketOf(customer));
        when(userRepository.findById(10L)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> ticketService.assignTechnician(1L, 10L, admin))
                .isInstanceOf(InvalidTechnicianException.class);
    }

    // ---------- history ----------

    @Test
    void historyOfUnknownTicketThrows() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getHistory(99L, admin)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void historyOfInvisibleTicketThrows() {
        givenTicket(ticketOf(otherCustomer));

        assertThatThrownBy(() -> ticketService.getHistory(1L, customer)).isInstanceOf(ResourceNotFoundException.class);
    }
}
