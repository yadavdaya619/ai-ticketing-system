package com.ttn.ticketing.system.core.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable value object representing a support ticket returned by the service layer.
 * Server-managed fields (id, createdBy, createdAt, updatedAt, revision) are never
 * accepted from client input.
 */
public final class Ticket {

    private final String id;
    private final String title;
    private final String description;
    private final TicketPriority priority;
    private final TicketStatus status;
    private final String assignedTo;
    private final String createdBy;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final long revision;

    private Ticket(Builder b) {
        this.id          = Objects.requireNonNull(b.id, "id");
        this.title       = Objects.requireNonNull(b.title, "title");
        this.description = Objects.requireNonNull(b.description, "description");
        this.priority    = Objects.requireNonNull(b.priority, "priority");
        this.status      = Objects.requireNonNull(b.status, "status");
        this.assignedTo  = b.assignedTo;
        this.createdBy   = Objects.requireNonNull(b.createdBy, "createdBy");
        this.createdAt   = Objects.requireNonNull(b.createdAt, "createdAt");
        this.updatedAt   = Objects.requireNonNull(b.updatedAt, "updatedAt");
        this.revision    = b.revision;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id).title(title).description(description)
                .priority(priority).status(status).assignedTo(assignedTo)
                .createdBy(createdBy).createdAt(createdAt).updatedAt(updatedAt)
                .revision(revision);
    }

    public String getId()          { return id; }
    public String getTitle()       { return title; }
    public String getDescription() { return description; }
    public TicketPriority getPriority() { return priority; }
    public TicketStatus getStatus() { return status; }
    /** Nullable — unassigned when null. */
    public String getAssignedTo()  { return assignedTo; }
    public String getCreatedBy()   { return createdBy; }
    public Instant getCreatedAt()  { return createdAt; }
    public Instant getUpdatedAt()  { return updatedAt; }
    public long getRevision()      { return revision; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ticket t)) return false;
        return revision == t.revision && Objects.equals(id, t.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, revision);
    }

    @Override
    public String toString() {
        return "Ticket{id='" + id + "', status=" + status + ", revision=" + revision + '}';
    }

    public static final class Builder {
        private String id;
        private String title;
        private String description;
        private TicketPriority priority;
        private TicketStatus status;
        private String assignedTo;
        private String createdBy;
        private Instant createdAt;
        private Instant updatedAt;
        private long revision;

        public Builder id(String id)                   { this.id = id;          return this; }
        public Builder title(String title)             { this.title = title;    return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder priority(TicketPriority priority) { this.priority = priority; return this; }
        public Builder status(TicketStatus status)     { this.status = status;  return this; }
        public Builder assignedTo(String assignedTo)   { this.assignedTo = assignedTo; return this; }
        public Builder createdBy(String createdBy)     { this.createdBy = createdBy; return this; }
        public Builder createdAt(Instant createdAt)    { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt)    { this.updatedAt = updatedAt; return this; }
        public Builder revision(long revision)         { this.revision = revision; return this; }

        public Ticket build() { return new Ticket(this); }
    }
}
