package com.ttn.ticketing.system.core.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable value object representing a comment on a support ticket.
 * Comments are plain text and immutable after creation.
 * Adding comments to a CANCELLED ticket is rejected by TicketTransitionPolicy.
 */
public final class Comment {

    private final String id;
    private final String ticketId;
    private final String message;
    private final String createdBy;
    private final Instant createdAt;

    public Comment(String id, String ticketId, String message, String createdBy, Instant createdAt) {
        this.id        = Objects.requireNonNull(id, "id");
        this.ticketId  = Objects.requireNonNull(ticketId, "ticketId");
        this.message   = Objects.requireNonNull(message, "message");
        this.createdBy = Objects.requireNonNull(createdBy, "createdBy");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId()        { return id; }
    public String getTicketId()  { return ticketId; }
    public String getMessage()   { return message; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Comment c)) return false;
        return Objects.equals(id, c.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return "Comment{id='" + id + "', ticketId='" + ticketId + "'}";
    }
}
