package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.Comment;

import java.time.LocalDateTime;

public record CommentResponse(Long id, UserSummary author, String text, LocalDateTime createdAt) {

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(comment.getId(), UserSummary.from(comment.getAuthor()),
                comment.getText(), comment.getCreatedAt());
    }
}
