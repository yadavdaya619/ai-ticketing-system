package com.ttn.ticketing.system.core.service;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
import com.ttn.ticketing.system.core.repository.TicketRepository;
import com.ttn.ticketing.system.core.repository.TicketSearchCriteria;
import com.ttn.ticketing.system.core.users.TicketAssigneeValidator;
import com.ttn.ticketing.system.core.validation.TicketValidator;
import com.ttn.ticketing.system.core.validation.ValidationResult;
import org.apache.sling.api.resource.PersistenceException;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.RepositoryException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * OSGi service that orchestrates ticket lifecycle operations.
 *
 * Ordering of operations for mutations:
 *   1. Load existing ticket (existence check and current state)
 *   2. Enforce state-machine / read-only rules
 *   3. Validate input fields
 *   4. Validate assignee group membership
 *   5. Delegate to TicketRepository
 *   6. Normalise any PersistenceException / RepositoryException to INTERNAL_ERROR
 */
@Component(service = TicketService.class)
public class TicketServiceImpl implements TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketServiceImpl.class);

    @Reference
    private TicketRepository repository;

    @Reference
    private TicketTransitionPolicy transitionPolicy;

    @Reference
    private TicketValidator validator;

    @Reference
    private TicketAssigneeValidator assigneeValidator;

    // -----------------------------------------------------------------------
    // TicketService implementation
    // -----------------------------------------------------------------------

    @Override
    public Ticket createTicket(String callerId, String title, String description,
                               String priorityStr, String assignedTo) {
        ValidationResult vr = validator.validateCreate(title, description, priorityStr, assignedTo);
        if (!vr.isValid()) {
            throw TicketException.validationFailed(vr.getFieldErrors());
        }

        if (assignedTo != null && !assignedTo.isBlank()) {
            assigneeValidator.validate(assignedTo);
        }

        Instant now = Instant.now();
        Ticket ticket = Ticket.builder()
                .id(UUID.randomUUID().toString())
                .title(title.trim())
                .description(description.trim())
                .priority(TicketPriority.valueOf(priorityStr.trim().toUpperCase()))
                .status(TicketStatus.OPEN)
                .assignedTo(blankToNull(assignedTo))
                .createdBy(callerId)
                .createdAt(now)
                .updatedAt(now)
                .revision(1L)
                .build();

        try {
            return repository.create(ticket);
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to create ticket", e);
        }
    }

    @Override
    public Ticket getTicket(String ticketId) {
        return repository.findById(ticketId)
                .orElseThrow(() -> TicketException.notFound(ticketId));
    }

    @Override
    public Ticket updateTicket(String ticketId, long revision,
                               String title, String description,
                               String priorityStr, String assignedTo) {
        Ticket current = getTicket(ticketId);
        transitionPolicy.assertCanUpdateFields(current.getStatus(), ticketId);

        ValidationResult vr = validator.validateUpdate(title, description, priorityStr, assignedTo);
        if (!vr.isValid()) {
            throw TicketException.validationFailed(vr.getFieldErrors());
        }

        if (assignedTo != null && !assignedTo.isBlank()) {
            assigneeValidator.validate(assignedTo);
        }

        String resolvedTitle       = title       != null ? title.trim()       : current.getTitle();
        String resolvedDescription = description != null ? description.trim() : current.getDescription();
        TicketPriority resolvedPriority = priorityStr != null
                ? TicketPriority.valueOf(priorityStr.trim().toUpperCase())
                : current.getPriority();
        String resolvedAssignee = assignedTo != null ? blankToNull(assignedTo) : current.getAssignedTo();

        try {
            return repository.updateFields(ticketId, revision,
                    resolvedTitle, resolvedDescription, resolvedPriority, resolvedAssignee);
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to update ticket " + ticketId, e);
        }
    }

    @Override
    public Ticket transitionStatus(String ticketId, long revision, String targetStatusStr) {
        if (targetStatusStr == null || targetStatusStr.isBlank()) {
            throw TicketException.validationFailed(
                    java.util.Map.of("status", "Status is required."));
        }

        TicketStatus targetStatus;
        try {
            targetStatus = TicketStatus.valueOf(targetStatusStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw TicketException.validationFailed(
                    java.util.Map.of("status", "Invalid status value: '" + targetStatusStr + "'."));
        }

        Ticket current = getTicket(ticketId);
        transitionPolicy.assertTransitionAllowed(current.getStatus(), targetStatus);

        try {
            return repository.updateStatus(ticketId, revision, targetStatus);
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to transition ticket " + ticketId, e);
        }
    }

    @Override
    public PagedResult<Ticket> searchTickets(String q, String statusStr, int page, int pageSize) {
        ValidationResult vr = validator.validateSearch(q, statusStr, page, pageSize);
        if (!vr.isValid()) {
            throw TicketException.validationFailed(vr.getFieldErrors());
        }

        TicketStatus statusFilter = null;
        if (statusStr != null && !statusStr.isBlank()) {
            statusFilter = TicketStatus.valueOf(statusStr.trim().toUpperCase());
        }

        TicketSearchCriteria criteria = new TicketSearchCriteria(q, statusFilter, page, pageSize);

        try {
            return repository.search(criteria);
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to search tickets", e);
        }
    }

    @Override
    public List<Comment> listComments(String ticketId) {
        getTicket(ticketId);
        try {
            return repository.listComments(ticketId);
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to list comments for ticket " + ticketId, e);
        }
    }

    @Override
    public Comment addComment(String ticketId, String text, String callerId) {
        Ticket current = getTicket(ticketId);
        transitionPolicy.assertCanAddComment(current.getStatus(), ticketId);

        ValidationResult vr = validator.validateComment(text);
        if (!vr.isValid()) {
            throw TicketException.validationFailed(vr.getFieldErrors());
        }

        Comment comment = new Comment(
                UUID.randomUUID().toString(),
                ticketId,
                text.trim(),
                callerId,
                Instant.now());

        try {
            return repository.addComment(comment, current.getRevision());
        } catch (TicketException e) {
            throw e;
        } catch (Exception e) {
            throw TicketException.internalError("Failed to add comment to ticket " + ticketId, e);
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
