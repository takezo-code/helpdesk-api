package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.domain.StatusHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {

    /** Oldest first, so the response reads like a timeline. Loads who changed it in the same query. */
    @EntityGraph(attributePaths = "changedBy")
    List<StatusHistory> findByTicketIdOrderByChangedAtAscIdAsc(Long ticketId);
}
