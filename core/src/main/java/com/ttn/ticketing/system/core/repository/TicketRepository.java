package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;

import java.util.List;
import java.util.Optional;

/**
 * Persistence boundary for tickets and their owned comments.
 */
public interface TicketRepository {

    Ticket create(Ticket ticket);

    Optional<Ticket> findById(String ticketId);

    Ticket updateFields(String ticketId, long expectedRevision, String title,
                        String description, TicketPriority priority, String assignedTo);

    Ticket updateStatus(String ticketId, long expectedRevision, TicketStatus status);

    PagedResult<Ticket> search(TicketSearchCriteria criteria);

    Comment addComment(Comment comment, long expectedRevision);

    List<Comment> listComments(String ticketId);
}
