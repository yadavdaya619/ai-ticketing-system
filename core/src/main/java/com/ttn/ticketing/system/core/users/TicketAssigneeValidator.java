package com.ttn.ticketing.system.core.users;

/**
 * Validates references to eligible ticket assignees.
 */
public interface TicketAssigneeValidator {

    /**
     * Validates an optional assignee ID.
     *
     * @throws com.ttn.ticketing.system.core.exception.TicketException when the ID is not
     *         an enabled, non-system member of {@code ticket-agents}
     */
    void validate(String userId);
}
