package com.portfolio.helpdesk.domain;

import com.portfolio.helpdesk.exception.InvalidStatusTransitionException;
import com.portfolio.helpdesk.exception.InvalidTechnicianException;
import com.portfolio.helpdesk.exception.TicketClosedException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Plain Java tests of the entity rules: no Spring, no database, no mocks.
 */
class TicketTest {

    private final User customer = new User("Ana", "ana@mail.com", "hashed", Role.CUSTOMER);
    private final User technician = new User("Tom", "tom@mail.com", "hashed", Role.TECHNICIAN);

    private Ticket newTicket() {
        return new Ticket("Printer", "It does not print", Priority.MEDIUM, customer);
    }

    private Ticket closedTicket() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);
        ticket.changeStatus(TicketStatus.CLOSED);
        return ticket;
    }

    @Test
    void validTransitionChangesStatusAndReturnsPrevious() {
        Ticket ticket = newTicket();

        TicketStatus previous = ticket.changeStatus(TicketStatus.IN_PROGRESS);

        assertThat(previous).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void invalidTransitionThrowsAndKeepsStatus() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.CLOSED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("Invalid status transition: OPEN -> CLOSED");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void resolvedTicketCanBeReopened() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);

        ticket.changeStatus(TicketStatus.IN_PROGRESS);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getClosedAt()).isNull();
    }

    @Test
    void closingRecordsClosedAtAndTotalServiceTime() {
        Ticket ticket = closedTicket();

        assertThat(ticket.getClosedAt()).isNotNull();
        assertThat(ticket.totalServiceTime()).isPresent();
        assertThat(ticket.totalServiceTime().get().isNegative()).isFalse();
    }

    @Test
    void openTicketHasNoTotalServiceTime() {
        assertThat(newTicket().totalServiceTime()).isEmpty();
    }

    @Test
    void closedTicketRejectsStatusChange() {
        Ticket ticket = closedTicket();

        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.IN_PROGRESS))
                .isInstanceOf(TicketClosedException.class);
    }

    @Test
    void closedTicketRejectsEdit() {
        Ticket ticket = closedTicket();

        assertThatThrownBy(() -> ticket.updateDetails("New", "New", Priority.HIGH))
                .isInstanceOf(TicketClosedException.class);
    }

    @Test
    void closedTicketRejectsAssignment() {
        Ticket ticket = closedTicket();

        assertThatThrownBy(() -> ticket.assignTechnician(technician))
                .isInstanceOf(TicketClosedException.class);
    }

    @Test
    void closedTicketRejectsComments() {
        Ticket ticket = closedTicket();

        assertThatThrownBy(() -> new Comment(ticket, customer, "Any news?"))
                .isInstanceOf(TicketClosedException.class);
    }

    @Test
    void assignsTechnician() {
        Ticket ticket = newTicket();

        ticket.assignTechnician(technician);

        assertThat(ticket.getTechnician()).isSameAs(technician);
    }

    @Test
    void rejectsAssigningUserWhoIsNotTechnician() {
        Ticket ticket = newTicket();
        User admin = new User("Root", "root@mail.com", "hashed", Role.ADMIN);

        assertThatThrownBy(() -> ticket.assignTechnician(customer)).isInstanceOf(InvalidTechnicianException.class);
        assertThatThrownBy(() -> ticket.assignTechnician(admin)).isInstanceOf(InvalidTechnicianException.class);
        assertThat(ticket.getTechnician()).isNull();
    }
}
