package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Comment;
import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.CommentRequest;
import com.portfolio.helpdesk.dto.CommentResponse;
import com.portfolio.helpdesk.exception.ResourceNotFoundException;
import com.portfolio.helpdesk.exception.TicketClosedException;
import com.portfolio.helpdesk.repository.CommentRepository;
import com.portfolio.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.portfolio.helpdesk.TestUsers.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private CommentService commentService;

    private final User customer = customer(10L);

    @Test
    void addSavesCommentWithAuthor() {
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse response = commentService.add(1L, new CommentRequest("  Any news? "), customer);

        assertThat(response.text()).isEqualTo("Any news?");
        assertThat(response.author().id()).isEqualTo(10L);
    }

    @Test
    void addRejectsClosedTicket() {
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);
        ticket.changeStatus(TicketStatus.CLOSED);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> commentService.add(1L, new CommentRequest("Hello"), customer))
                .isInstanceOf(TicketClosedException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void addRejectsTicketOfAnotherCustomer() {
        Ticket ticket = new Ticket("Title", "Description", Priority.LOW, customer(11L));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> commentService.add(1L, new CommentRequest("Hello"), customer))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void listThrowsWhenTicketDoesNotExist() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.list(99L, customer)).isInstanceOf(ResourceNotFoundException.class);
    }
}
