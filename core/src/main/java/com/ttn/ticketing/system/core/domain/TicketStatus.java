package com.ttn.ticketing.system.core.domain;

/**
 * Lifecycle states for a support ticket.
 *
 * Allowed transitions are enforced exclusively by TicketTransitionPolicy:
 *   OPEN         → IN_PROGRESS, CANCELLED
 *   IN_PROGRESS  → RESOLVED, CANCELLED
 *   RESOLVED     → CLOSED
 *   CLOSED       → (terminal)
 *   CANCELLED    → (terminal)
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    CANCELLED
}
