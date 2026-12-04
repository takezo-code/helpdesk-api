package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.domain.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** Oldest first, like a chat. Loads the author in the same query. */
    @EntityGraph(attributePaths = "author")
    List<Comment> findByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);
}
