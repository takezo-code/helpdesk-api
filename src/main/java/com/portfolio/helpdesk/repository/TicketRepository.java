package com.portfolio.helpdesk.repository;

import com.portfolio.helpdesk.domain.Ticket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * JpaSpecificationExecutor adds findAll(Specification, Pageable): the WHERE clause is built
 * from small reusable pieces (see TicketSpecifications) depending on which filters were sent.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    /**
     * @EntityGraph loads customer and technician in the same query (JOIN), avoiding the "N+1 problem":
     * one query for the page plus one extra query per ticket to fetch its users.
     */
    @Override
    @EntityGraph(attributePaths = {"customer", "technician"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);
}
