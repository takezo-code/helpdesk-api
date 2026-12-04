package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Comment;
import com.portfolio.helpdesk.domain.Ticket;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.CommentRequest;
import com.portfolio.helpdesk.dto.CommentResponse;
import com.portfolio.helpdesk.exception.ResourceNotFoundException;
import com.portfolio.helpdesk.repository.CommentRepository;
import com.portfolio.helpdesk.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;

    public CommentService(CommentRepository commentRepository, TicketRepository ticketRepository) {
        this.commentRepository = commentRepository;
        this.ticketRepository = ticketRepository;
    }

    /** The Comment constructor rejects closed tickets (TicketClosedException -> 422). */
    @Transactional
    public CommentResponse add(Long ticketId, CommentRequest request, User author) {
        Ticket ticket = getVisibleTicket(ticketId, author);
        Comment comment = new Comment(ticket, author, request.text().trim());
        return CommentResponse.from(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(Long ticketId, User currentUser) {
        getVisibleTicket(ticketId, currentUser);
        return commentRepository.findByTicketIdOrderByCreatedAtAscIdAsc(ticketId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    /** Only users who can see the ticket can read or write its comments (404 otherwise). */
    private Ticket getVisibleTicket(Long id, User currentUser) {
        return ticketRepository.findById(id)
                .filter(ticket -> ticket.isVisibleTo(currentUser))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }
}
