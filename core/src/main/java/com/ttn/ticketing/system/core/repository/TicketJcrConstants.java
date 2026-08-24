package com.ttn.ticketing.system.core.repository;

/**
 * JCR paths and property names used by ticket persistence.
 */
final class TicketJcrConstants {

    static final String SUBSERVICE_TICKETS = "tickets";
    static final String TICKETS_ROOT = "/content/ai-ticketing-system/data/tickets";
    static final String TICKET_RESOURCE_TYPE = "ai-ticketing-system/data/ticket";
    static final String COMMENTS = "comments";

    static final String PN_ID = "id";
    static final String PN_TITLE = "title";
    static final String PN_TITLE_LOWER = "titleLower";
    static final String PN_DESCRIPTION = "description";
    static final String PN_PRIORITY = "priority";
    static final String PN_STATUS = "status";
    static final String PN_ASSIGNED_TO = "assignedTo";
    static final String PN_CREATED_BY = "createdBy";
    static final String PN_CREATED_AT = "createdAt";
    static final String PN_UPDATED_AT = "updatedAt";
    static final String PN_REVISION = "revision";
    static final String PN_TICKET_ID = "ticketId";
    static final String PN_MESSAGE = "message";

    private TicketJcrConstants() {
    }
}
