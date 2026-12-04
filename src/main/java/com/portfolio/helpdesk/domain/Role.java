package com.portfolio.helpdesk.domain;

/**
 * User profile. Defines what each user is allowed to do.
 */
public enum Role {
    /** Opens tickets and only sees their own. */
    CUSTOMER,
    /** Handles tickets assigned to them (or not assigned yet). */
    TECHNICIAN,
    /** Sees and manages everything. */
    ADMIN
}
