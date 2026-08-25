package com.ttn.ticketing.system.core.servlet;

import com.ttn.ticketing.system.core.domain.Ticket;
import com.ttn.ticketing.system.core.exception.TicketException;
import com.ttn.ticketing.system.core.policy.TicketTransitionPolicy;
import com.ttn.ticketing.system.core.service.TicketService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.apache.sling.servlets.annotations.SlingServletResourceTypes;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;

/**
 * GET  /content/ai-ticketing-system/api/tickets.item.json/{ticketId} — read a ticket
 * PUT  /content/ai-ticketing-system/api/tickets.item.json/{ticketId} — update a ticket
 *
 * The ticket UUID is extracted from the URL suffix.
 * PUT requires Content-Type: application/json and CSRF token (enforced by AEM's CSRFFilter).
 */
@Component(service = Servlet.class)
@SlingServletResourceTypes(
        resourceTypes = "ai-ticketing-system/api/tickets",
        selectors     = "item",
        extensions    = "json",
        methods       = {HttpConstants.METHOD_GET, HttpConstants.METHOD_PUT}
)
public class TicketItemServlet extends SlingAllMethodsServlet {

    private static final Logger log = LoggerFactory.getLogger(TicketItemServlet.class);

    @Reference
    private transient TicketService ticketService;

    @Reference
    private transient TicketTransitionPolicy transitionPolicy;

    // -----------------------------------------------------------------------
    // GET — read ticket
    // -----------------------------------------------------------------------

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;

        String ticketId = ApiHelper.requireSuffixId(request, response);
        if (ticketId == null) return;

        try {
            Ticket ticket = ticketService.getTicket(ticketId);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK,
                    TicketJson.ticket(ticket, transitionPolicy.allowedTransitions(ticket.getStatus())));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error reading ticket {}", ticketId, ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }

    // -----------------------------------------------------------------------
    // PUT — update ticket fields
    // -----------------------------------------------------------------------

    @Override
    protected void doPut(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws ServletException, IOException {

        if (ApiHelper.requireAuthenticated(request, response) == null) return;
        if (!ApiHelper.requireJsonContentType(request, response)) return;

        String ticketId = ApiHelper.requireSuffixId(request, response);
        if (ticketId == null) return;

        String body     = ApiHelper.readBody(request);
        String title    = ApiHelper.jsonString(body, "title");
        String desc     = ApiHelper.jsonString(body, "description");
        String priority = ApiHelper.jsonString(body, "priority");
        String assignee = ApiHelper.jsonString(body, "assignee");
        Long   revision = ApiHelper.jsonLong(body, "revision");

        if (revision == null) {
            ApiHelper.sendError(response,
                    SlingHttpServletResponse.SC_BAD_REQUEST,
                    TicketException.VALIDATION_FAILED,
                    "Field 'revision' is required.");
            return;
        }

        try {
            Ticket ticket = ticketService.updateTicket(ticketId, revision, title, desc, priority, assignee);
            ApiHelper.sendSuccess(response, SlingHttpServletResponse.SC_OK,
                    TicketJson.ticket(ticket, transitionPolicy.allowedTransitions(ticket.getStatus())));
        } catch (TicketException ex) {
            ApiHelper.sendError(response, ex);
        } catch (Exception ex) {
            log.error("Unexpected error updating ticket {}", ticketId, ex);
            ApiHelper.sendInternalError(response, ex);
        }
    }
}
