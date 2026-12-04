package com.portfolio.helpdesk.controller;

import com.portfolio.helpdesk.domain.Priority;
import com.portfolio.helpdesk.domain.TicketStatus;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.AssignTechnicianRequest;
import com.portfolio.helpdesk.dto.PageResponse;
import com.portfolio.helpdesk.dto.StatusChangeRequest;
import com.portfolio.helpdesk.dto.StatusHistoryResponse;
import com.portfolio.helpdesk.dto.TicketRequest;
import com.portfolio.helpdesk.dto.TicketResponse;
import com.portfolio.helpdesk.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    /** Returns 201 Created with a Location header pointing to the new ticket. */
    @PostMapping
    @Operation(summary = "Open a new ticket")
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody TicketRequest request,
                                                 @AuthenticationPrincipal User currentUser) {
        TicketResponse created = ticketService.create(request, currentUser);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Example: GET /api/tickets?status=OPEN&priority=HIGH&page=0&size=10&sort=createdAt,desc
     * Spring builds the Pageable from page/size/sort; @PageableDefault applies when they are missing.
     */
    @GetMapping
    @Operation(summary = "List tickets with pagination and optional filters")
    public PageResponse<TicketResponse> findAll(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Priority priority,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            @AuthenticationPrincipal User currentUser) {
        return ticketService.findAll(status, priority, pageable, currentUser);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a ticket by id")
    public TicketResponse findById(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ticketService.findById(id, currentUser);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit title, description and priority")
    public TicketResponse update(@PathVariable Long id,
                                 @Valid @RequestBody TicketRequest request,
                                 @AuthenticationPrincipal User currentUser) {
        return ticketService.update(id, request, currentUser);
    }

    /** PATCH because only one field of the ticket changes (the status), not the whole resource. */
    @PatchMapping("/{id}/status")
    @Operation(summary = "Change the ticket status (validated transitions)")
    public TicketResponse changeStatus(@PathVariable Long id,
                                       @Valid @RequestBody StatusChangeRequest request,
                                       @AuthenticationPrincipal User currentUser) {
        return ticketService.changeStatus(id, request.status(), currentUser);
    }

    @PatchMapping("/{id}/technician")
    @Operation(summary = "Assign a technician to the ticket")
    public TicketResponse assignTechnician(@PathVariable Long id,
                                           @Valid @RequestBody AssignTechnicianRequest request,
                                           @AuthenticationPrincipal User currentUser) {
        return ticketService.assignTechnician(id, request.technicianId(), currentUser);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "List the status changes of a ticket, oldest first")
    public List<StatusHistoryResponse> history(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ticketService.getHistory(id, currentUser);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a ticket (admin only)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ticketService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
