package com.ttn.ticketing.system.core.policy;

import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import org.osgi.service.component.annotations.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Enforces the support-ticket status state machine and terminal-state rules.
 *
 * State machine (source: docs/spec.md):
 *   OPEN        → IN_PROGRESS, CANCELLED
 *   IN_PROGRESS → RESOLVED, CANCELLED
 *   RESOLVED    → CLOSED
 *   CLOSED      → (terminal — no transitions, no field updates, comments allowed)
 *   CANCELLED   → (terminal — no transitions, no field updates, no comments)
 *
 * This component has no external dependencies and is safe to use in unit tests
 * without an OSGi container by instantiating it directly.
 */
@Component(service = TicketTransitionPolicy.class)
public class TicketTransitionPolicy {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED;

    static {
        Map<TicketStatus, Set<TicketStatus>> map = new EnumMap<>(TicketStatus.class);
        map.put(TicketStatus.OPEN,
                EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        map.put(TicketStatus.IN_PROGRESS,
                EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        map.put(TicketStatus.RESOLVED,
                EnumSet.of(TicketStatus.CLOSED));
        map.put(TicketStatus.CLOSED,
                EnumSet.noneOf(TicketStatus.class));
        map.put(TicketStatus.CANCELLED,
                EnumSet.noneOf(TicketStatus.class));
        ALLOWED = Collections.unmodifiableMap(map);
    }

    /**
     * Returns true if the transition from {@code from} to {@code to} is permitted.
     *
     * @throws NullPointerException if either argument is null
     */
    public boolean isTransitionAllowed(TicketStatus from, TicketStatus to) {
        if (from == null || to == null) {
            throw new NullPointerException("Status arguments must not be null");
        }
        return ALLOWED.getOrDefault(from, Collections.emptySet()).contains(to);
    }

    /**
     * Asserts that the transition is allowed, throwing {@link TicketException} with
     * code {@code INVALID_TRANSITION} if not.
     */
    public void assertTransitionAllowed(TicketStatus from, TicketStatus to) {
        if (!isTransitionAllowed(from, to)) {
            throw TicketException.invalidTransition(from, to);
        }
    }

    /**
     * Returns true if a ticket with the given status permits field updates
     * (title, description, priority, assignee). Only non-terminal statuses allow edits.
     */
    public boolean canUpdateFields(TicketStatus status) {
        if (status == null) throw new NullPointerException("status must not be null");
        return status == TicketStatus.OPEN
                || status == TicketStatus.IN_PROGRESS
                || status == TicketStatus.RESOLVED;
    }

    /**
     * Asserts that the ticket with the given status allows field updates.
     *
     * @throws TicketException code TICKET_READ_ONLY when status is CLOSED or CANCELLED
     */
    public void assertCanUpdateFields(TicketStatus status, String ticketId) {
        if (!canUpdateFields(status)) {
            throw TicketException.ticketReadOnly(ticketId);
        }
    }

    /**
     * Returns true if a comment may be added to a ticket with the given status.
     * Comments are allowed on all statuses except CANCELLED.
     */
    public boolean canAddComment(TicketStatus status) {
        if (status == null) throw new NullPointerException("status must not be null");
        return status != TicketStatus.CANCELLED;
    }

    /**
     * Asserts that a comment may be added to the ticket.
     *
     * @throws TicketException code COMMENT_NOT_ALLOWED when status is CANCELLED
     */
    public void assertCanAddComment(TicketStatus status, String ticketId) {
        if (!canAddComment(status)) {
            throw TicketException.commentNotAllowed(ticketId);
        }
    }

    /**
     * Returns the set of valid next statuses for a given current status.
     * Returns an empty set for terminal statuses.
     */
    public Set<TicketStatus> allowedTransitions(TicketStatus from) {
        if (from == null) throw new NullPointerException("status must not be null");
        return ALLOWED.getOrDefault(from, Collections.emptySet());
    }
}
