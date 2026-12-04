package com.portfolio.helpdesk.dto;

import com.portfolio.helpdesk.domain.User;

/**
 * Short version of a user, used inside other responses (e.g. the customer of a ticket).
 */
public record UserSummary(Long id, String name) {

    /** Returns null for a missing user (e.g. a ticket without technician). */
    public static UserSummary from(User user) {
        return user == null ? null : new UserSummary(user.getId(), user.getName());
    }
}
