package com.portfolio.helpdesk.controller;

import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.CommentRequest;
import com.portfolio.helpdesk.dto.CommentResponse;
import com.portfolio.helpdesk.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Comments are a sub-resource of a ticket, so the URL nests them under /api/tickets/{ticketId}.
 */
@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@Tag(name = "Comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment to a ticket")
    public CommentResponse add(@PathVariable Long ticketId,
                               @Valid @RequestBody CommentRequest request,
                               @AuthenticationPrincipal User currentUser) {
        return commentService.add(ticketId, request, currentUser);
    }

    @GetMapping
    @Operation(summary = "List the comments of a ticket, oldest first")
    public List<CommentResponse> list(@PathVariable Long ticketId, @AuthenticationPrincipal User currentUser) {
        return commentService.list(ticketId, currentUser);
    }
}
