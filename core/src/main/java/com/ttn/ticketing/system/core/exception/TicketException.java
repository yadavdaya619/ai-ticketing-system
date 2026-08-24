package com.ttn.ticketing.system.core.exception;

import com.ttn.ticketing.system.core.domain.TicketStatus;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Application exception carrying a stable machine-readable code and an HTTP status.
 * Used by services and servlets to produce consistent error responses.
 *
 * Stable codes match the API contract in docs/api-contract.md.
 */
public class TicketException extends RuntimeException {

    public static final String VALIDATION_FAILED       = "VALIDATION_FAILED";
    public static final String INVALID_TRANSITION      = "INVALID_TRANSITION";
    public static final String TICKET_READ_ONLY        = "TICKET_READ_ONLY";
    public static final String COMMENT_NOT_ALLOWED     = "COMMENT_NOT_ALLOWED";
    public static final String PAGE_SIZE_EXCEEDED      = "PAGE_SIZE_EXCEEDED";
    public static final String INVALID_ASSIGNEE        = "INVALID_ASSIGNEE";
    public static final String TICKET_VERSION_CONFLICT = "TICKET_VERSION_CONFLICT";
    public static final String TICKET_NOT_FOUND        = "TICKET_NOT_FOUND";
    public static final String UNSUPPORTED_MEDIA_TYPE  = "UNSUPPORTED_MEDIA_TYPE";
    public static final String UNAUTHORIZED            = "UNAUTHORIZED";
    public static final String INTERNAL_ERROR          = "INTERNAL_ERROR";

    private final String code;
    private final int httpStatus;
    private final Map<String, String> fieldErrors;

    private TicketException(String code, int httpStatus, String message,
                             Map<String, String> fieldErrors, Throwable cause) {
        super(message, cause);
        this.code       = Objects.requireNonNull(code, "code");
        this.httpStatus = httpStatus;
        this.fieldErrors = fieldErrors == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(fieldErrors);
    }

    public String getCode()                    { return code; }
    public int getHttpStatus()                 { return httpStatus; }
    public Map<String, String> getFieldErrors(){ return fieldErrors; }

    // --- Factory methods ---

    public static TicketException validationFailed(Map<String, String> fieldErrors) {
        return new TicketException(VALIDATION_FAILED, 400,
                "One or more fields are invalid.", fieldErrors, null);
    }

    public static TicketException invalidTransition(TicketStatus from, TicketStatus to) {
        return new TicketException(INVALID_TRANSITION, 400,
                "Transition from " + from + " to " + to + " is not allowed.", null, null);
    }

    public static TicketException ticketReadOnly(String ticketId) {
        return new TicketException(TICKET_READ_ONLY, 400,
                "Ticket " + ticketId + " is in a terminal state and cannot be updated.", null, null);
    }

    public static TicketException commentNotAllowed(String ticketId) {
        return new TicketException(COMMENT_NOT_ALLOWED, 400,
                "Comments cannot be added to a CANCELLED ticket: " + ticketId, null, null);
    }

    public static TicketException pageSizeExceeded(int requested, int max) {
        return new TicketException(PAGE_SIZE_EXCEEDED, 400,
                "Requested page size " + requested + " exceeds maximum " + max + ".", null, null);
    }

    public static TicketException invalidAssignee(String userId) {
        return new TicketException(INVALID_ASSIGNEE, 400,
                "User '" + userId + "' is not a member of the ticket-agents group.", null, null);
    }

    public static TicketException versionConflict(String ticketId) {
        return new TicketException(TICKET_VERSION_CONFLICT, 409,
                "Ticket " + ticketId + " was modified by another user. Please reload and try again.", null, null);
    }

    public static TicketException notFound(String ticketId) {
        return new TicketException(TICKET_NOT_FOUND, 404,
                "Ticket not found: " + ticketId, null, null);
    }

    public static TicketException internalError(String message, Throwable cause) {
        return new TicketException(INTERNAL_ERROR, 500, message, null, cause);
    }
}
