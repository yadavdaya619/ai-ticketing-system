package com.ttn.ticketing.system.core.service;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;

import java.util.List;

/**
 * Application service for support ticket lifecycle operations.
 *
 * This interface is the single entry point for all ticket mutations and queries.
 * Servlets (Phase 5) call this service; they do not touch the repository directly.
 *
 * All factory methods that need a caller identity accept {@code callerId} —
 * the AEM user ID from {@code SlingHttpServletRequest.getRemoteUser()}.
 *
 * Throws {@link com.ttn.ticketing.system.core.exception.TicketException} for all
 * business-rule and persistence failures with stable HTTP-mappable error codes.
 */
public interface TicketService {

    /**
     * Creates a new ticket in OPEN state.
     *
     * @param callerId    AEM user ID of the requester (becomes createdBy)
     * @param title       1–150 characters, required
     * @param description 1–4000 characters, required
     * @param priorityStr enum name (case-insensitive), required
     * @param assignedTo  nullable; when present must be an enabled ticket-agents member
     * @return the persisted ticket with revision = 1
     */
    Ticket createTicket(String callerId, String title, String description,
                        String priorityStr, String assignedTo);

    /**
     * Returns a ticket by ID or throws {@code TICKET_NOT_FOUND}.
     */
    Ticket getTicket(String ticketId);

    /**
     * Updates the mutable fields of a ticket.
     * Rejected for CLOSED or CANCELLED tickets.
     *
     * @param revision must match the last-read revision; mismatch → TICKET_VERSION_CONFLICT
     */
    Ticket updateTicket(String ticketId, long revision,
                        String title, String description,
                        String priorityStr, String assignedTo);

    /**
     * Transitions a ticket to a new status following the state machine.
     *
     * @param targetStatusStr enum name of the desired status
     * @param revision        must match the last-read revision
     */
    Ticket transitionStatus(String ticketId, long revision, String targetStatusStr);

    /**
     * Searches and paginates tickets.
     *
     * @param q        optional keyword matched against titleLower; null means no filter
     * @param statusStr optional exact status filter; null means no filter
     * @param page     1-based page number
     * @param pageSize 1–50; throws PAGE_SIZE_EXCEEDED if &gt; 50
     */
    PagedResult<Ticket> searchTickets(String q, String statusStr, int page, int pageSize);

    /**
     * Returns all comments for a ticket ordered by createdAt ascending.
     * Throws TICKET_NOT_FOUND if the ticket does not exist.
     */
    List<Comment> listComments(String ticketId);

    /**
     * Adds a plain-text comment to a ticket.
     * Rejected for CANCELLED tickets.
     *
     * @param callerId AEM user ID of the commenter (becomes author)
     * @param text     1–2000 characters, required
     * @return the persisted comment
     */
    Comment addComment(String ticketId, String text, String callerId);
}
