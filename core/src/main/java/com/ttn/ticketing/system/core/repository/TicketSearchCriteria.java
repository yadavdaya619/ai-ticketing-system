package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.TicketStatus;
import com.ttn.ticketing.system.core.exception.TicketException;

import java.util.Locale;

/**
 * Immutable, validated criteria for a bounded ticket search.
 */
public record TicketSearchCriteria(String query, TicketStatus status, int page, int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 50;

    public TicketSearchCriteria {
        if (page < 1) {
            throw TicketException.validationFailed(
                    java.util.Map.of("page", "Page must be 1 or greater."));
        }
        if (pageSize < 1) {
            throw TicketException.validationFailed(
                    java.util.Map.of("pageSize", "Page size must be 1 or greater."));
        }
        if (pageSize > MAX_PAGE_SIZE) {
            throw TicketException.pageSizeExceeded(pageSize, MAX_PAGE_SIZE);
        }
        query = query == null || query.isBlank()
                ? null
                : query.trim().toLowerCase(Locale.ROOT);
    }

    public static TicketSearchCriteria defaults() {
        return new TicketSearchCriteria(null, null, 1, DEFAULT_PAGE_SIZE);
    }

    public long offset() {
        return Math.multiplyExact((long) page - 1L, pageSize);
    }
}
