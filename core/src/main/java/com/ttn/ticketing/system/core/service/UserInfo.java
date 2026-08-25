package com.ttn.ticketing.system.core.service;

import java.util.Objects;

/**
 * Immutable value object representing an eligible ticket assignee.
 * Populated from the ticket-agents group in JCR.
 */
public final class UserInfo {

    private final String id;
    private final String name;
    private final String email;

    public UserInfo(String id, String name, String email) {
        this.id    = Objects.requireNonNull(id, "id");
        this.name  = name  != null ? name  : id;
        this.email = email != null ? email : "";
    }

    public String getId()    { return id; }
    public String getName()  { return name; }
    public String getEmail() { return email; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserInfo u)) return false;
        return Objects.equals(id, u.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return "UserInfo{id='" + id + "', name='" + name + "'}";
    }
}
