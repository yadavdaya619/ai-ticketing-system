package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.PagedResult;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.service.UserInfo;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Serialises domain objects to the JSON shapes defined in api-contract.md.
 *
 * All output uses a minimal hand-rolled serialiser so no extra compile-time
 * dependency is needed; the escaping follows RFC 8259 §7.
 */
public final class TicketJson {

    private TicketJson() {}

    // -----------------------------------------------------------------------
    // Ticket
    // -----------------------------------------------------------------------

    /** Serialises a ticket with an empty allowedTransitions array (used by list endpoints). */
    public static String ticket(Ticket t) {
        return ticket(t, Collections.emptySet());
    }

    /** Serialises a ticket including the allowed status transitions for the detail endpoints. */
    public static String ticket(Ticket t, Set<TicketStatus> allowedTransitions) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(q(t.getId())).append(",");
        sb.append("\"title\":").append(q(t.getTitle())).append(",");
        sb.append("\"description\":").append(q(t.getDescription())).append(",");
        sb.append("\"priority\":").append(q(t.getPriority().name())).append(",");
        sb.append("\"status\":").append(q(t.getStatus().name())).append(",");
        sb.append("\"assignee\":").append(qNullable(t.getAssignedTo())).append(",");
        sb.append("\"createdBy\":").append(q(t.getCreatedBy())).append(",");
        sb.append("\"createdAt\":").append(q(t.getCreatedAt().toString())).append(",");
        sb.append("\"updatedAt\":").append(q(t.getUpdatedAt().toString())).append(",");
        sb.append("\"revision\":").append(t.getRevision()).append(",");
        sb.append("\"allowedTransitions\":[");
        boolean first = true;
        for (TicketStatus ts : allowedTransitions) {
            if (!first) sb.append(',');
            sb.append(q(ts.name()));
            first = false;
        }
        sb.append("]}");
        return sb.toString();
    }

    public static String ticketList(PagedResult<Ticket> page) {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        boolean first = true;
        for (Ticket t : page.getItems()) {
            if (!first) sb.append(',');
            sb.append(ticket(t));
            first = false;
        }
        sb.append("],\"page\":").append(page.getPage());
        sb.append(",\"pageSize\":").append(page.getPageSize());
        sb.append(",\"hasMore\":").append(page.isHasMore());
        sb.append('}');
        return sb.toString();
    }

    // -----------------------------------------------------------------------
    // Comment
    // -----------------------------------------------------------------------

    public static String comment(Comment c) {
        return "{" +
                "\"id\":" + q(c.getId()) + "," +
                "\"ticketId\":" + q(c.getTicketId()) + "," +
                "\"text\":" + q(c.getMessage()) + "," +
                "\"author\":" + q(c.getCreatedBy()) + "," +
                "\"createdAt\":" + q(c.getCreatedAt().toString()) +
                "}";
    }

    /** Returns a bare JSON array of comments (frontend expects Comment[], not a wrapper object). */
    public static String commentList(List<Comment> comments) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Comment c : comments) {
            if (!first) sb.append(',');
            sb.append(comment(c));
            first = false;
        }
        sb.append("]");
        return sb.toString();
    }

    // -----------------------------------------------------------------------
    // Users
    // -----------------------------------------------------------------------

    /** Returns a bare JSON array of users (frontend expects User[], not a wrapper object). */
    public static String userList(List<UserInfo> users) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (UserInfo u : users) {
            if (!first) sb.append(',');
            sb.append("{\"id\":").append(q(u.getId()));
            sb.append(",\"displayName\":").append(q(u.getName()));
            sb.append('}');
            first = false;
        }
        sb.append("]");
        return sb.toString();
    }

    // -----------------------------------------------------------------------
    // Error
    // -----------------------------------------------------------------------

    public static String error(TicketException ex) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"status\":").append(ex.getHttpStatus());
        sb.append(",\"code\":").append(q(ex.getCode()));
        sb.append(",\"message\":").append(q(ex.getMessage()));
        Map<String, String> fe = ex.getFieldErrors();
        if (!fe.isEmpty()) {
            sb.append(",\"fieldErrors\":{");
            boolean first = true;
            for (Map.Entry<String, String> e : fe.entrySet()) {
                if (!first) sb.append(',');
                sb.append(q(e.getKey())).append(':').append(q(e.getValue()));
                first = false;
            }
            sb.append('}');
        }
        sb.append('}');
        return sb.toString();
    }

    public static String simpleError(int status, String code, String message) {
        return "{\"status\":" + status +
                ",\"code\":" + q(code) +
                ",\"message\":" + q(message) + "}";
    }

    // -----------------------------------------------------------------------
    // RFC 8259 string quoting
    // -----------------------------------------------------------------------

    static String q(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 10);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    static String qNullable(String s) {
        return s == null ? "null" : q(s);
    }
}
