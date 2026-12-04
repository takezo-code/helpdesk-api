package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.StatusHistory;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.TicketRequest;
import com.portfolio.helpdesk.dto.TicketResponse;
import com.portfolio.helpdesk.exception.InvalidStatusTransitionException;
import com.portfolio.helpdesk.exception.InvalidTechnicianException;
import com.portfolio.helpdesk.exception.ResourceNotFoundException;
import com.portfolio.helpdesk.repository.StatusHistoryRepository;
import com.portfolio.helpdesk.repository.TicketRepository;
import com.portfolio.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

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

    private final User customer = new User("Ana", "ana@mail.com", "hashed", Role.CUSTOMER);

    @Test
    void createOpensTicketForCurrentUserWithoutTechnician() {
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse response = ticketService.create(
                new TicketRequest("  Printer broken ", "It does not print", Priority.HIGH), customer);

        assertThat(response.title()).isEqualTo("Printer broken");
        assertThat(response.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(response.priority()).isEqualTo(Priority.HIGH);
        assertThat(response.customer().name()).isEqualTo("Ana");
        assertThat(response.technician()).isNull();
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.closedAt()).isNull();
    }

    @Test
    void updateChangesDetailsAndUpdatedAt() {
        Ticket ticket = new Ticket("Old title", "Old description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketResponse response = ticketService.update(1L, new TicketRequest("New title", "New description", Priority.MEDIUM));

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(response.updatedAt()).isAfterOrEqualTo(response.createdAt());
    }

    @Test
    void findByIdThrowsWhenTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Ticket not found: 99");
    }

    @Test
    void changeStatusRecordsHistoryWithPreviousStatusAndUser() {
        User technician = new User("Tom", "tom@mail.com", "hashed", Role.TECHNICIAN);
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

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
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.changeStatus(1L, TicketStatus.RESOLVED, customer))
                .isInstanceOf(InvalidStatusTransitionException.class);
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void assignTechnicianSetsTechnician() {
        User technician = new User("Tom", "tom@mail.com", "hashed", Role.TECHNICIAN);
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(userRepository.findById(2L)).thenReturn(Optional.of(technician));

        TicketResponse response = ticketService.assignTechnician(1L, 2L);

        assertThat(response.technician().name()).isEqualTo("Tom");
    }

    @Test
    void assignTechnicianRejectsUnknownUser() {
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.assignTechnician(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found: 99");
    }

    @Test
    void assignTechnicianRejectsCustomer() {
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(userRepository.findById(3L)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> ticketService.assignTechnician(1L, 3L))
                .isInstanceOf(InvalidTechnicianException.class);
    }

    @Test
    void historyOfUnknownTicketThrows() {
        when(ticketRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> ticketService.getHistory(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteThrowsWhenTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
        verify(ticketRepository, never()).delete(any(Ticket.class));
    }
}
