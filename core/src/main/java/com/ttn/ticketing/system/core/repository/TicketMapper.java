package com.ttn.ticketing.system.core.repository;

import com.ttn.ticketing.system.core.domain.Comment;
import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.domain.TicketPriority;
import com.ttn.ticketing.system.core.domain.TicketStatus;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ValueMap;

import java.time.Instant;
import java.util.Calendar;

import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_ASSIGNED_TO;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_CREATED_AT;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_CREATED_BY;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_DESCRIPTION;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_ID;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_MESSAGE;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_PRIORITY;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_REVISION;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_STATUS;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_TICKET_ID;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_TITLE;
import static com.ttn.ticketing.system.core.repository.TicketJcrConstants.PN_UPDATED_AT;

final class TicketMapper {

    Ticket toTicket(Resource resource) {
        ValueMap values = resource.getValueMap();
        return Ticket.builder()
                .id(required(values, PN_ID, String.class))
                .title(required(values, PN_TITLE, String.class))
                .description(required(values, PN_DESCRIPTION, String.class))
                .priority(TicketPriority.valueOf(required(values, PN_PRIORITY, String.class)))
                .status(TicketStatus.valueOf(required(values, PN_STATUS, String.class)))
                .assignedTo(values.get(PN_ASSIGNED_TO, String.class))
                .createdBy(required(values, PN_CREATED_BY, String.class))
                .createdAt(toInstant(required(values, PN_CREATED_AT, Calendar.class)))
                .updatedAt(toInstant(required(values, PN_UPDATED_AT, Calendar.class)))
                .revision(required(values, PN_REVISION, Long.class))
                .build();
    }

    Comment toComment(Resource resource) {
        ValueMap values = resource.getValueMap();
        return new Comment(
                required(values, PN_ID, String.class),
                required(values, PN_TICKET_ID, String.class),
                required(values, PN_MESSAGE, String.class),
                required(values, PN_CREATED_BY, String.class),
                toInstant(required(values, PN_CREATED_AT, Calendar.class)));
    }

    private <T> T required(ValueMap values, String property, Class<T> type) {
        T value = values.get(property, type);
        if (value == null) {
            throw new IllegalStateException("Missing required ticket property: " + property);
        }
        return value;
    }

    private Instant toInstant(Calendar calendar) {
        return calendar.toInstant();
    }
}
