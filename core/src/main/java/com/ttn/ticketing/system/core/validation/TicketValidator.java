package com.ttn.ticketing.system.core.validation;

import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import org.osgi.service.component.annotations.Component;

import java.util.Locale;

/**
 * Field-level validator for ticket, comment, and search inputs.
 *
 * Rules are taken from docs/spec.md Validation Baseline (locked 2026-08-24):
 *   title       — required on create, trimmed, 1–150 chars
 *   description — required on create, trimmed, 1–4000 chars
 *   priority    — required on create, must be a valid TicketPriority name
 *   assignedTo  — optional; presence only validated here (group membership in service layer)
 *   comment     — required, trimmed, 1–2000 chars
 *   searchTerm  — optional, trimmed, max 200 chars
 *   pageSize    — 1–50
 *
 * This component has no external dependencies and may be instantiated directly
 * in unit tests.
 */
@Component(service = TicketValidator.class)
public class TicketValidator {

    public static final int TITLE_MAX       = 150;
    public static final int DESCRIPTION_MAX = 4000;
    public static final int COMMENT_MAX     = 2000;
    public static final int SEARCH_MAX      = 200;
    public static final int PAGE_SIZE_MIN   = 1;
    public static final int PAGE_SIZE_MAX   = 50;

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Validates all required fields for a create-ticket request.
     * Returns a {@link ValidationResult}; does not throw.
     */
    public ValidationResult validateCreate(String title, String description,
                                           String priorityStr, String assignedTo) {
        ValidationResult.Builder b = ValidationResult.builder();
        validateRequiredTitle(title, b);
        validateRequiredDescription(description, b);
        validateRequiredPriority(priorityStr, b);
        validateOptionalAssignedTo(assignedTo, b);
        return b.build();
    }

    /**
     * Validates fields supplied for an update-ticket request.
     * All fields are optional (partial update); only fields that are non-null are checked.
     */
    public ValidationResult validateUpdate(String title, String description,
                                           String priorityStr, String assignedTo) {
        ValidationResult.Builder b = ValidationResult.builder();
        if (title != null)       validateRequiredTitle(title, b);
        if (description != null) validateRequiredDescription(description, b);
        if (priorityStr != null) validateRequiredPriority(priorityStr, b);
        validateOptionalAssignedTo(assignedTo, b);
        return b.build();
    }

    /**
     * Validates the message for an add-comment request.
     */
    public ValidationResult validateComment(String message) {
        ValidationResult.Builder b = ValidationResult.builder();
        String trimmed = trim(message);
        if (trimmed.isEmpty()) {
            b.error("message", "Comment message is required.");
        } else if (trimmed.length() > COMMENT_MAX) {
            b.error("message", "Comment must be at most " + COMMENT_MAX + " characters.");
        }
        return b.build();
    }

    /**
     * Validates list/search query parameters.
     *
     * @param q        optional keyword; null/empty means no keyword filter
     * @param statusStr optional status filter; null/empty means all statuses
     * @param page     1-based page number
     * @param pageSize desired page size
     */
    public ValidationResult validateSearch(String q, String statusStr, int page, int pageSize) {
        ValidationResult.Builder b = ValidationResult.builder();
        if (q != null && !q.isBlank() && q.trim().length() > SEARCH_MAX) {
            b.error("q", "Search term must be at most " + SEARCH_MAX + " characters.");
        }
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                TicketStatus.valueOf(statusStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                b.error("status", "Invalid status value: '" + statusStr + "'.");
            }
        }
        if (page < 1) {
            b.error("page", "Page must be 1 or greater.");
        }
        if (pageSize < PAGE_SIZE_MIN || pageSize > PAGE_SIZE_MAX) {
            b.error("pageSize", "Page size must be between " + PAGE_SIZE_MIN
                    + " and " + PAGE_SIZE_MAX + ".");
        }
        return b.build();
    }

    /**
     * Validates a page size in isolation and throws immediately if it exceeds the max.
     * Used by servlets before constructing a full request object.
     */
    public void assertPageSize(int pageSize) {
        if (pageSize > PAGE_SIZE_MAX) {
            throw TicketException.pageSizeExceeded(pageSize, PAGE_SIZE_MAX);
        }
    }

    /**
     * Derives the indexed search property from a display title:
     * trims whitespace and lowercases using a locale-independent mapping.
     */
    public String toTitleLower(String title) {
        if (title == null) return "";
        return title.trim().toLowerCase(Locale.ROOT);
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private void validateRequiredTitle(String title, ValidationResult.Builder b) {
        String t = trim(title);
        if (t.isEmpty()) {
            b.error("title", "Title is required.");
        } else if (t.length() > TITLE_MAX) {
            b.error("title", "Title must be at most " + TITLE_MAX + " characters.");
        }
    }

    private void validateRequiredDescription(String description, ValidationResult.Builder b) {
        String d = trim(description);
        if (d.isEmpty()) {
            b.error("description", "Description is required.");
        } else if (d.length() > DESCRIPTION_MAX) {
            b.error("description", "Description must be at most " + DESCRIPTION_MAX + " characters.");
        }
    }

    private void validateRequiredPriority(String priorityStr, ValidationResult.Builder b) {
        if (priorityStr == null || priorityStr.isBlank()) {
            b.error("priority", "Priority is required.");
            return;
        }
        try {
            TicketPriority.valueOf(priorityStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            b.error("priority", "Invalid priority value: '" + priorityStr + "'.");
        }
    }

    private void validateOptionalAssignedTo(String assignedTo, ValidationResult.Builder b) {
        if (assignedTo != null && assignedTo.isBlank()) {
            b.error("assignedTo", "Assignee ID must not be blank if provided.");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
